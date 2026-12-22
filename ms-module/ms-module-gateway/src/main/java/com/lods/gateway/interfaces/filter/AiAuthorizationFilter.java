package com.lods.gateway.interfaces.filter;

import com.lods.gateway.interfaces.model.authorization.AiAuthorizationInput;
import com.lods.gateway.interfaces.model.authorization.TrustedIdentity;
import com.lods.gateway.interfaces.model.authorization.TrustedRequestContext;

import com.lods.gateway.application.service.authorization.AiAuthorizationApplicationService;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.interfaces.assembler.AiAuthorizationInterfaceAssembler;
import com.lods.types.error.ProjectErrorCode;
import com.lods.types.error.ProjectException;
import com.lods.types.response.BaseResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 在网关接口边界解析 AI 请求、调用完整鉴权用例并写入可信头。
 * 核心跳转：{@link AiAuthorizationApplicationService} -> 下游 GatewayFilterChain。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiAuthorizationFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_HEADER = "X-MS-User-Id";
    public static final String SUBJECT_TYPE_HEADER = "X-MS-Subject-Type";
    public static final String ROLE_CODE_HEADER = "X-MS-Role-Code";
    public static final String PERMISSION_VERSION_HEADER = "X-MS-Permission-Version";
    public static final String REQUEST_ID_HEADER = "X-MS-Request-Id";

    private static final String AI_PATH = "/api/ai";
    private static final String AI_PATH_PREFIX = AI_PATH + "/";
    private static final String INTERNAL_HEADER_PREFIX = "X-MS-";
    private static final String INTERNAL_AUTH_KEY_HEADER = "X-Internal-Auth-Key";
    private static final String REQUEST_ID_SOURCE_HEADER = "X-Request-Id";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final Pattern SAFE_REQUEST_ID =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}");

    private final AiAuthorizationApplicationService authorizationService;
    private final AiAuthorizationInterfaceAssembler assembler;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = canonicalPath(request.getPath().pathWithinApplication());
        if ((!AI_PATH.equals(path) && !path.startsWith(AI_PATH_PREFIX))
                || HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        String requestId = resolveRequestId(request.getHeaders());
        exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);
        AiAuthorizationInput input = new AiAuthorizationInput(
                path, extractBearerToken(request.getHeaders()), requestId);

        return authorizationService.authorize(assembler.toCommand(input))
                .map(assembler::toTrustedContext)
                .flatMap(context -> chain.filter(withTrustedHeaders(exchange, context)))
                .onErrorResume(error -> handleFailure(exchange, error, path, requestId));
    }

    private ServerWebExchange withTrustedHeaders(
            ServerWebExchange exchange,
            TrustedRequestContext context) {
        TrustedIdentity identity = context.getIdentity();
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    removeClientSuppliedInternalHeaders(headers);
                    headers.remove(HttpHeaders.AUTHORIZATION);
                    headers.set(USER_ID_HEADER, String.valueOf(identity.getSubjectId()));
                    headers.set(SUBJECT_TYPE_HEADER, identity.getSubjectType().name());
                    headers.set(ROLE_CODE_HEADER, identity.getRoleCode());
                    headers.set(PERMISSION_VERSION_HEADER,
                            String.valueOf(identity.getPermissionVersion()));
                    headers.set(REQUEST_ID_HEADER, context.getRequestId());
                })
                .build();
        return exchange.mutate().request(request).build();
    }

    private void removeClientSuppliedInternalHeaders(HttpHeaders headers) {
        headers.remove(INTERNAL_AUTH_KEY_HEADER);
        List<String> forgedHeaders = headers.headerNames().stream()
                .filter(name -> name.toUpperCase(Locale.ROOT).startsWith(INTERNAL_HEADER_PREFIX))
                .toList();
        forgedHeaders.forEach(headers::remove);
    }

    private Mono<Void> handleFailure(
            ServerWebExchange exchange,
            Throwable error,
            String path,
            String requestId) {
        if (error instanceof ProjectException projectException) {
            return writeError(exchange, projectException.getErrorCode(), requestId);
        }

        log.warn("AI 网关下游异常 path={} requestId={} error={}",
                path, requestId, error.getClass().getSimpleName());
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(new ProjectException(
                    GatewayErrorCode.GATEWAY_RESPONSE_COMMITTED, error));
        }
        return writeError(
                exchange, GatewayErrorCode.GATEWAY_DOWNSTREAM_UNAVAILABLE, requestId);
    }

    private Mono<Void> writeError(
            ServerWebExchange exchange,
            ProjectErrorCode errorCode,
            String requestId) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(new ProjectException(
                    GatewayErrorCode.GATEWAY_RESPONSE_COMMITTED));
        }

        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(
                    BaseResponse.failure(errorCode, requestId));
        } catch (Exception exception) {
            body = ("{\"code\":\"" + errorCode.code()
                    + "\",\"msg\":\"" + errorCode.message()
                    + "\",\"tid\":\"" + requestId + "\"}").getBytes(StandardCharsets.UTF_8);
        }

        exchange.getResponse().setStatusCode(HttpStatusCode.valueOf(errorCode.httpStatus()));
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-store");
        exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);
        exchange.getResponse().getHeaders().setContentLength(body.length);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
    }

    private String resolveRequestId(HttpHeaders headers) {
        String candidate = headers.getFirst(REQUEST_ID_SOURCE_HEADER);
        if (candidate != null && SAFE_REQUEST_ID.matcher(candidate).matches()) {
            return candidate;
        }
        return UUID.randomUUID().toString();
    }

    private String extractBearerToken(HttpHeaders headers) {
        String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorization)
                || authorization.length() <= BEARER_PREFIX.length()
                || !authorization.regionMatches(
                true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return null;
        }
        return authorization.substring(BEARER_PREFIX.length()).trim();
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
        return result.toString();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
