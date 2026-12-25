package com.lods.gateway.interfaces.filter;

import com.lods.gateway.error.GatewayErrorCode;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectErrorCode;
import com.lods.types.error.ProjectException;
import com.lods.types.response.BaseResponse;
import com.lods.util.BearerSessionKey;
import com.lods.util.DigestUtil;
import com.lods.util.SnowflakeId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 统一 Gateway 入口：依次完成请求标识与可信头清洗、Bearer 会话鉴权、
 * 写请求幂等控制及 SSE 游标规范化。
 * 核心跳转：入站 HTTP -> {@link GatewayEntryFilter} -> 下游路由链。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayEntryFilter implements GlobalFilter, Ordered {

    public static final int ORDER = -1_000;

    public static final String REQUEST_ID_HEADER = "X-MS-Request-Id";
    public static final String USER_ID_HEADER = "X-MS-User-Id";
    public static final String BEARER_SESSION_HEADER = "X-MS-Bearer-Session";
    public static final String AFTER_SEQ_HEADER = "X-MS-After-Seq";
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    public static final Duration IDEMPOTENCY_TTL = Duration.ofSeconds(300);
    public static final String IDEMPOTENCY_KEY_PREFIX = "ms:gateway:idempotency:";

    private static final String ANONYMOUS_SCOPE = "anonymous";
    private static final String BEARER_SCHEME = "Bearer";
    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;
    private static final String AFTER_SEQ_PARAM = "afterSeq";
    private static final String LAST_EVENT_ID_HEADER = "Last-Event-ID";

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/guest",
            "/api/auth/refresh",
            "/api/auth/ping",
            "/api/auth/infra");
    private static final Set<String> PUBLIC_AUTH_ISSUANCE_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/guest",
            "/api/auth/refresh");
    private static final Set<HttpMethod> IDEMPOTENCY_SAFE_METHODS =
            Set.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS);
    private static final List<String> CLIENT_CONTROLLED_HEADERS = List.of(
            USER_ID_HEADER,
            "X-MS-Subject-Id",
            "X-MS-Subject-Type",
            "X-MS-Token-Expires-At",
            "X-MS-Token-Hash",
            "X-MS-Role-Code",
            "X-MS-Permission-Version",
            "X-MS-Display-Name",
            BEARER_SESSION_HEADER,
            AFTER_SEQ_HEADER);
    private static final Set<String> SUPPORTED_SUBJECT_TYPES = Set.of("USER", "GUEST");
    private static final Pattern SSE_EVENTS_PATH =
            Pattern.compile("^/api/ai/runs/[^/]+/events$");
    private static final Pattern NON_NEGATIVE_DECIMAL = Pattern.compile("[0-9]+");

    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = SnowflakeId.nextId();
        String canonicalPath = canonicalPath(
                exchange.getRequest().getPath().pathWithinApplication());
        exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);

        ServerWebExchange sanitizedExchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .headers(headers -> {
                            CLIENT_CONTROLLED_HEADERS.forEach(headers::remove);
                            headers.remove(REQUEST_ID_HEADER);
                            headers.set(REQUEST_ID_HEADER, requestId);
                        })
                        .build())
                .build();

        return authenticateIfRequired(sanitizedExchange, canonicalPath)
                .flatMap(session -> {
                    ServerWebExchange authenticatedExchange =
                            injectTrustedIdentity(sanitizedExchange, session);
                    return applyIdempotency(authenticatedExchange, canonicalPath, session)
                            .flatMap(idempotentExchange ->
                                    applySseCursor(idempotentExchange, canonicalPath))
                            .flatMap(chain::filter);
                })
                .onErrorResume(error -> handleFailure(sanitizedExchange, error, requestId));
    }

    private Mono<AuthenticatedSession> authenticateIfRequired(
            ServerWebExchange exchange,
            String canonicalPath) {
        HttpMethod method = exchange.getRequest().getMethod();
        if (HttpMethod.OPTIONS.equals(method) || PUBLIC_PATHS.contains(canonicalPath)) {
            return Mono.just(AuthenticatedSession.anonymous());
        }

        String token = extractBearerToken(exchange.getRequest().getHeaders());
        if (token == null) {
            return Mono.error(ProjectException.of(
                    GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING));
        }

        String redisKey = BearerSessionKey.fromToken(token);
        return readRedis(redisKey)
                .switchIfEmpty(Mono.error(ProjectException.of(
                        GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID)))
                .flatMap(rawJson -> validateSession(rawJson));
    }

    private Mono<AuthenticatedSession> validateSession(String rawJson) {
        try {
            BearerSession session = objectMapper.readValue(rawJson, BearerSession.class);
            if (session == null
                    || session.getSubjectId() == null
                    || session.getSubjectId() <= 0L
                    || !SUPPORTED_SUBJECT_TYPES.contains(session.getSubjectType())
                    || session.getExpiresAtEpochSecond() == null
                    || session.getExpiresAtEpochSecond() <= Instant.now().getEpochSecond()) {
                return Mono.error(ProjectException.of(
                        GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID));
            }
            return Mono.just(AuthenticatedSession.authenticated(session, rawJson));
        } catch (Exception exception) {
            return Mono.error(ProjectException.of(
                    GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID));
        }
    }

    private ServerWebExchange injectTrustedIdentity(
            ServerWebExchange exchange,
            AuthenticatedSession authenticatedSession) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(HttpHeaders.AUTHORIZATION);
                    if (authenticatedSession.isAnonymous()) {
                        return;
                    }
                    BearerSession session = authenticatedSession.session();
                    String encodedSession = Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(authenticatedSession.rawJson()
                                    .getBytes(StandardCharsets.UTF_8));
                    if ("USER".equals(session.getSubjectType())) {
                        headers.set(USER_ID_HEADER, String.valueOf(session.getSubjectId()));
                    }
                    headers.set(BEARER_SESSION_HEADER, encodedSession);
                })
                .build();
        return exchange.mutate().request(request).build();
    }

    private Mono<ServerWebExchange> applyIdempotency(
            ServerWebExchange exchange,
            String canonicalPath,
            AuthenticatedSession authenticatedSession) {
        String idempotencyKey = exchange.getRequest()
                .getHeaders()
                .getFirst(IDEMPOTENCY_KEY_HEADER);
        ServerWebExchange downstreamExchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .headers(headers -> headers.remove(IDEMPOTENCY_KEY_HEADER))
                        .build())
                .build();
        HttpMethod method = exchange.getRequest().getMethod();
        if (IDEMPOTENCY_SAFE_METHODS.contains(method)
                || PUBLIC_AUTH_ISSUANCE_PATHS.contains(canonicalPath)) {
            return Mono.just(downstreamExchange);
        }

        if (!isValidIdempotencyKey(idempotencyKey)) {
            return Mono.error(ProjectException.of(
                    GatewayErrorCode.GATEWAY_IDEMPOTENCY_KEY_INVALID));
        }

        String redisKey = idempotencyRedisKey(
                authenticatedSession, method, canonicalPath, idempotencyKey);
        String requestId = exchange.getResponse()
                .getHeaders()
                .getFirst(REQUEST_ID_HEADER);
        return Mono.defer(() -> redisTemplate.opsForValue()
                        .setIfAbsent(redisKey, requestId, IDEMPOTENCY_TTL))
                .onErrorMap(error -> redisUnavailable(error))
                .flatMap(acquired -> {
                    if (Boolean.TRUE.equals(acquired)) {
                        return Mono.just(downstreamExchange);
                    }
                    if (!Boolean.FALSE.equals(acquired)) {
                        return Mono.error(redisUnavailable(null));
                    }
                    return readRedis(redisKey)
                            .switchIfEmpty(Mono.error(redisUnavailable(null)))
                            .flatMap(firstRequestId -> writeError(
                                    exchange,
                                    GatewayErrorCode.GATEWAY_IDEMPOTENCY_CONFLICT,
                                    firstRequestId))
                            .then(Mono.empty());
                });
    }

    private Mono<ServerWebExchange> applySseCursor(
            ServerWebExchange exchange,
            String canonicalPath) {
        if (!SSE_EVENTS_PATH.matcher(canonicalPath).matches()) {
            return Mono.just(exchange);
        }

        long cursor;
        try {
            cursor = resolveSseCursor(exchange.getRequest());
        } catch (IllegalArgumentException exception) {
            return Mono.error(ProjectException.of(
                    GatewayErrorCode.GATEWAY_SSE_CURSOR_INVALID));
        }

        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(AFTER_SEQ_HEADER);
                    headers.set(AFTER_SEQ_HEADER, Long.toString(cursor));
                })
                .build();
        return Mono.just(exchange.mutate().request(request).build());
    }

    private long resolveSseCursor(ServerHttpRequest request) {
        MultiValueMap<String, String> queryParams = request.getQueryParams();
        String rawCursor;
        if (queryParams.containsKey(AFTER_SEQ_PARAM)) {
            rawCursor = queryParams.getFirst(AFTER_SEQ_PARAM);
        } else {
            rawCursor = request.getHeaders().getFirst(LAST_EVENT_ID_HEADER);
            if (rawCursor == null) {
                return 0L;
            }
        }

        if (rawCursor == null || !NON_NEGATIVE_DECIMAL.matcher(rawCursor).matches()) {
            throw new IllegalArgumentException("Invalid SSE cursor");
        }
        try {
            return Long.parseLong(rawCursor);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("SSE cursor overflow", exception);
        }
    }

    private Mono<String> readRedis(String redisKey) {
        return Mono.defer(() -> redisTemplate.opsForValue().get(redisKey))
                .onErrorMap(error -> redisUnavailable(error));
    }

    private ProjectException redisUnavailable(Throwable cause) {
        GatewayErrorCode errorCode = GatewayErrorCode.GATEWAY_REDIS_UNAVAILABLE;
        return cause == null
                ? ProjectException.of(errorCode)
                : ProjectException.of(errorCode, cause);
    }

    private boolean isValidIdempotencyKey(String idempotencyKey) {
        return StringUtils.hasText(idempotencyKey)
                && idempotencyKey.length() <= MAX_IDEMPOTENCY_KEY_LENGTH;
    }

    private String idempotencyRedisKey(
            AuthenticatedSession authenticatedSession,
            HttpMethod method,
            String canonicalPath,
            String idempotencyKey) {
        String principal = authenticatedSession.isAnonymous()
                ? ANONYMOUS_SCOPE
                : authenticatedSession.session().getSubjectType()
                        + ":" + authenticatedSession.session().getSubjectId();
        String methodName = method == null ? "" : method.name();
        String scope = principal + ":" + methodName + ":"
                + canonicalPath + ":" + idempotencyKey;
        return IDEMPOTENCY_KEY_PREFIX + DigestUtil.sha256Hex(scope);
    }

    private String extractBearerToken(HttpHeaders headers) {
        String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorization)
                || authorization.length() <= BEARER_SCHEME.length()
                || !authorization.regionMatches(
                        true, 0, BEARER_SCHEME, 0, BEARER_SCHEME.length())) {
            return null;
        }
        char separator = authorization.charAt(BEARER_SCHEME.length());
        if (separator != ' ' && separator != '\t') {
            return null;
        }
        String token = authorization.substring(BEARER_SCHEME.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private String canonicalPath(PathContainer path) {
        StringBuilder result = new StringBuilder(path.value().length());
        for (PathContainer.Element element : path.elements()) {
            if (element instanceof PathContainer.PathSegment segment) {
                result.append(segment.valueToMatch());
            } else {
                result.append(element.value());
            }
        }
        return result.length() == 0 ? "/" : result.toString();
    }

    private Mono<Void> handleFailure(
            ServerWebExchange exchange,
            Throwable error,
            String requestId) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(error);
        }
        if (error instanceof ProjectException projectException) {
            return writeError(exchange, projectException.getErrorCode(), requestId);
        }

        log.warn("Gateway 下游异常 requestId={} error={}",
                requestId, error.getClass().getSimpleName());
        return writeError(
                exchange, GatewayErrorCode.GATEWAY_DOWNSTREAM_UNAVAILABLE, requestId);
    }

    private Mono<Void> writeError(
            ServerWebExchange exchange,
            ProjectErrorCode errorCode,
            String tid) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ProjectException.of(
                    GatewayErrorCode.GATEWAY_RESPONSE_COMMITTED));
        }

        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(BaseResponse.failure(errorCode, tid));
        } catch (Exception exception) {
            body = fallbackErrorBody(errorCode, tid);
        }

        String requestId = response.getHeaders().getFirst(REQUEST_ID_HEADER);
        response.setStatusCode(HttpStatusCode.valueOf(errorCode.httpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().setContentLength(body.length);
        response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-store");
        if (StringUtils.hasText(requestId)) {
            response.getHeaders().set(REQUEST_ID_HEADER, requestId);
        }
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    private byte[] fallbackErrorBody(ProjectErrorCode errorCode, String tid) {
        String body = "{\"code\":\"" + escapeJson(errorCode.code())
                + "\",\"msg\":\"" + escapeJson(errorCode.message())
                + "\",\"tid\":\"" + escapeJson(tid) + "\"}";
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    private static final class AuthenticatedSession {

        private final BearerSession session;
        private final String rawJson;

        private AuthenticatedSession(BearerSession session, String rawJson) {
            this.session = session;
            this.rawJson = rawJson;
        }

        private static AuthenticatedSession anonymous() {
            return new AuthenticatedSession(null, null);
        }

        private static AuthenticatedSession authenticated(
                BearerSession session,
                String rawJson) {
            return new AuthenticatedSession(session, rawJson);
        }

        private boolean isAnonymous() {
            return session == null;
        }

        private BearerSession session() {
            return session;
        }

        private String rawJson() {
            return rawJson;
        }
    }
}
