package com.lods.gateway.interfaces.filter;

import com.lods.gateway.error.GatewayErrorCode;
import com.lods.types.auth.BearerSession;
import com.lods.util.BearerSessionKey;
import com.lods.util.DigestUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GatewayEntryFilterTest {

    private static final String TOKEN = "valid-token";
    private static final String REQUEST_ID_PATTERN = "\\d{18}";
    private static final Pattern REQUEST_ID = Pattern.compile(REQUEST_ID_PATTERN);
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    private ReactiveStringRedisTemplate redisTemplate;
    private ReactiveValueOperations<String, String> valueOperations;
    private GatewayEntryFilter filter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(ReactiveStringRedisTemplate.class);
        valueOperations = mock(ReactiveValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        filter = new GatewayEntryFilter(redisTemplate, OBJECT_MAPPER);
    }

    @Test
    void authenticatesUserAndRemovesForgedAndBearerHeaders() {
        String rawSession = rawUserSession(42L, 300L);
        stubSession(TOKEN, rawSession);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/ai/sessions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                .header(GatewayEntryFilter.USER_ID_HEADER, "999")
                .header("X-MS-Subject-Id", "999")
                .header("X-MS-Subject-Type", "USER")
                .header("X-MS-Token-Expires-At", "9999999999")
                .header("X-MS-Token-Hash", "forged-hash")
                .header("X-MS-Role-Code", "SYSTEM_ADMIN")
                .header("X-MS-Permission-Version", "999")
                .header("X-MS-Display-Name", "forged")
                .header(GatewayEntryFilter.BEARER_SESSION_HEADER, "forged-session")
                .header(GatewayEntryFilter.AFTER_SEQ_HEADER, "999")
                .header(GatewayEntryFilter.REQUEST_ID_HEADER, "client-request-id")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        HttpHeaders headers = forwarded.getRequest().getHeaders();
        assertThat(headers.getFirst(GatewayEntryFilter.USER_ID_HEADER)).isEqualTo("42");
        assertThat(headers.getFirst(GatewayEntryFilter.BEARER_SESSION_HEADER))
                .isEqualTo(encodeSession(rawSession));
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
        assertThat(headers.getFirst(GatewayEntryFilter.REQUEST_ID_HEADER))
                .matches(REQUEST_ID_PATTERN);
        assertThat(headers.headerNames())
                .doesNotContain(
                        "X-MS-Subject-Id",
                        "X-MS-Subject-Type",
                        "X-MS-Token-Expires-At",
                        "X-MS-Token-Hash",
                        "X-MS-Role-Code",
                        "X-MS-Permission-Version",
                        "X-MS-Display-Name",
                        GatewayEntryFilter.AFTER_SEQ_HEADER);
        assertThat(exchange.getResponse().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER))
                .isEqualTo(headers.getFirst(GatewayEntryFilter.REQUEST_ID_HEADER));
        verify(valueOperations).get(BearerSessionKey.fromToken(TOKEN));
    }

    @Test
    void authenticatesGuestWithoutInjectingUserId() {
        String rawSession = rawGuestSession(17L, 300L);
        stubSession(TOKEN, rawSession);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header(GatewayEntryFilter.USER_ID_HEADER, "999")
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        HttpHeaders headers = forwarded.getRequest().getHeaders();
        assertThat(headers.getFirst(GatewayEntryFilter.USER_ID_HEADER)).isNull();
        assertThat(headers.getFirst(GatewayEntryFilter.BEARER_SESSION_HEADER))
                .isEqualTo(encodeSession(rawSession));
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
    }

    @Test
    void rejectsMissingAuthorizationWithUnified401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1").build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.UNAUTHORIZED,
                GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING,
                null);
        assertThat(chained).isFalse();
        verifyNoInteractions(valueOperations);
    }

    static Stream<Arguments> invalidSessions() {
        long validExpiry = Instant.now().plusSeconds(300).getEpochSecond();
        return Stream.of(
                Arguments.of("malformed-json", "not-json"),
                Arguments.of("missing-subject", sessionJson(null, "USER", validExpiry)),
                Arguments.of("non-positive-subject", sessionJson(0L, "USER", validExpiry)),
                Arguments.of("unsupported-type", sessionJson(42L, "ADMIN", validExpiry)),
                Arguments.of("expired", sessionJson(42L, "USER", validExpiry - 600L)),
                Arguments.of("missing-expiry", sessionJson(42L, "USER", null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSessions")
    void rejectsInvalidBearerSession(String scenario, String rawSession) {
        stubSession(TOKEN, rawSession);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.UNAUTHORIZED,
                GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID,
                null);
        assertThat(chained).isFalse();
        assertThat(exchange.getResponse().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER))
                .matches(REQUEST_ID_PATTERN);
    }

    @Test
    void rejectsMissingRedisBearerSession() {
        when(valueOperations.get(BearerSessionKey.fromToken(TOKEN)))
                .thenReturn(Mono.empty());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.UNAUTHORIZED,
                GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID,
                null);
    }

    @Test
    void returns503WhenReadingBearerSessionFails() {
        when(valueOperations.get(BearerSessionKey.fromToken(TOKEN)))
                .thenReturn(Mono.error(new IllegalStateException("redis down")));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.SERVICE_UNAVAILABLE,
                GatewayErrorCode.GATEWAY_REDIS_UNAVAILABLE,
                null);
        assertThat(chained).isFalse();
    }

    @ParameterizedTest
    @MethodSource("publicRequests")
    void allowsOnlyConfiguredPublicPathsAndOptions(
            HttpMethod method,
            String path) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.method(method, path).build());
        ServerWebExchange forwarded = forwardAndCapture(exchange);

        assertThat(forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER))
                .matches(REQUEST_ID_PATTERN);
        verifyNoInteractions(valueOperations);
    }

    static Stream<Arguments> publicRequests() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/auth/login"),
                Arguments.of(HttpMethod.POST, "/api/auth/guest"),
                Arguments.of(HttpMethod.POST, "/api/auth/refresh"),
                Arguments.of(HttpMethod.GET, "/api/auth/ping"),
                Arguments.of(HttpMethod.GET, "/api/auth/infra"),
                Arguments.of(HttpMethod.OPTIONS, "/api/game/state"));
    }

    @Test
    void requiresIdempotencyForAnonymousNonIssuancePublicPost() {
        String expectedKey = idempotencyKey(
                "anonymous", "POST", "/api/auth/ping", "anonymous-idem");
        when(valueOperations.setIfAbsent(
                eq(expectedKey),
                anyString(),
                eq(GatewayEntryFilter.IDEMPOTENCY_TTL)))
                .thenReturn(Mono.just(true));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/ping")
                        .header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, "anonymous-idem")
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        String requestId = forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER);
        verify(valueOperations).setIfAbsent(
                expectedKey, requestId, GatewayEntryFilter.IDEMPOTENCY_TTL);
    }

    @Test
    void acquiresIdempotencyAtomicallyWithTtlUsingCanonicalPathAndRequestId() {
        stubValidUserSession();
        String expectedKey = idempotencyKey(
                "USER:42", "POST", "/api/ai/sessions", "idem-1");
        when(valueOperations.setIfAbsent(
                eq(expectedKey),
                anyString(),
                eq(Duration.ofSeconds(300))))
                .thenReturn(Mono.just(true));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/sessions;version=1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, "idem-1")
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        String requestId = forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER);
        assertThat(requestId).matches(REQUEST_ID_PATTERN);
        assertThat(forwarded.getRequest().getHeaders()
                .getFirst(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER)).isNull();
        verify(valueOperations).setIfAbsent(
                expectedKey, requestId, Duration.ofSeconds(300));
    }

    @Test
    void duplicateIdempotencyRequestReturnsFirstRequestIdWithoutChaining() {
        stubValidUserSession();
        String expectedKey = idempotencyKey(
                "USER:42", "POST", "/api/ai/sessions", "idem-duplicate");
        when(valueOperations.get(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            if (BearerSessionKey.fromToken(TOKEN).equals(key)) {
                return Mono.just(rawUserSession(42L, 300L));
            }
            if (expectedKey.equals(key)) {
                return Mono.just("first-request-id");
            }
            return Mono.empty();
        });
        when(valueOperations.setIfAbsent(
                eq(expectedKey),
                anyString(),
                eq(GatewayEntryFilter.IDEMPOTENCY_TTL)))
                .thenReturn(Mono.just(false));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, "idem-duplicate")
                        .build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.CONFLICT,
                GatewayErrorCode.GATEWAY_IDEMPOTENCY_CONFLICT,
                "first-request-id");
        assertThat(chained).isFalse();
        verify(valueOperations).get(expectedKey);
    }

    @ParameterizedTest
    @MethodSource("invalidIdempotencyKeys")
    void rejectsMissingBlankOrTooLongIdempotencyKey(String idempotencyKey) {
        stubValidUserSession();
        MockServerHttpRequest.BaseBuilder<?> builder =
                MockServerHttpRequest.post("/api/ai/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN);
        if (idempotencyKey != null) {
            builder.header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, idempotencyKey);
        }
        MockServerWebExchange exchange = MockServerWebExchange.from(builder.build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.BAD_REQUEST,
                GatewayErrorCode.GATEWAY_IDEMPOTENCY_KEY_INVALID,
                null);
        assertThat(chained).isFalse();
        verify(valueOperations, never()).setIfAbsent(
                anyString(), anyString(), eq(GatewayEntryFilter.IDEMPOTENCY_TTL));
    }

    static Stream<String> invalidIdempotencyKeys() {
        return Stream.of(null, "", "   ", "x".repeat(129));
    }

    @Test
    void returns503WhenAtomicIdempotencyWriteFails() {
        stubValidUserSession();
        when(valueOperations.setIfAbsent(
                anyString(),
                anyString(),
                eq(GatewayEntryFilter.IDEMPOTENCY_TTL)))
                .thenReturn(Mono.error(new IllegalStateException("redis down")));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, "idem-error")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.SERVICE_UNAVAILABLE,
                GatewayErrorCode.GATEWAY_REDIS_UNAVAILABLE,
                null);
    }

    @Test
    void returns503WhenReadingDuplicateRequestIdFails() {
        String expectedKey = idempotencyKey(
                "USER:42", "POST", "/api/ai/sessions", "idem-read-error");
        when(valueOperations.get(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            if (BearerSessionKey.fromToken(TOKEN).equals(key)) {
                return Mono.just(rawUserSession(42L, 300L));
            }
            if (expectedKey.equals(key)) {
                return Mono.error(new IllegalStateException("redis down"));
            }
            return Mono.empty();
        });
        when(valueOperations.setIfAbsent(
                eq(expectedKey),
                anyString(),
                eq(GatewayEntryFilter.IDEMPOTENCY_TTL)))
                .thenReturn(Mono.just(false));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header(GatewayEntryFilter.IDEMPOTENCY_KEY_HEADER, "idem-read-error")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.SERVICE_UNAVAILABLE,
                GatewayErrorCode.GATEWAY_REDIS_UNAVAILABLE,
                null);
    }

    @Test
    void safeMethodsDoNotRequireIdempotencyKey() {
        stubValidUserSession();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());

        forwardAndCapture(exchange);

        verify(valueOperations, never()).setIfAbsent(
                anyString(), anyString(), eq(GatewayEntryFilter.IDEMPOTENCY_TTL));
    }

    @Test
    void enforcesAuthenticationBeforeIdempotencyAndSseCursor() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/runs/run-1/events?afterSeq=bad")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.UNAUTHORIZED,
                GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING,
                null);
        verifyNoInteractions(valueOperations);
    }

    @Test
    void enforcesIdempotencyBeforeSseCursor() {
        stubValidUserSession();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/runs/run-1/events?afterSeq=bad")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.BAD_REQUEST,
                GatewayErrorCode.GATEWAY_IDEMPOTENCY_KEY_INVALID,
                null);
    }

    @Test
    void sseCursorPrefersQueryAndNormalizesTrailingZeros() {
        stubValidUserSession();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1/events?afterSeq=0007")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header("Last-Event-ID", "9")
                        .header(GatewayEntryFilter.AFTER_SEQ_HEADER, "999")
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        assertThat(forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.AFTER_SEQ_HEADER)).isEqualTo("7");
    }

    @Test
    void sseCursorFallsBackToLastEventId() {
        stubValidUserSession();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .header("Last-Event-ID", "0012")
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        assertThat(forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.AFTER_SEQ_HEADER)).isEqualTo("12");
    }

    @Test
    void sseCursorDefaultsToZero() {
        stubValidUserSession();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());

        ServerWebExchange forwarded = forwardAndCapture(exchange);

        assertThat(forwarded.getRequest().getHeaders().getFirst(
                GatewayEntryFilter.AFTER_SEQ_HEADER)).isEqualTo("0");
    }

    @ParameterizedTest
    @MethodSource("invalidSseRequests")
    void rejectsInvalidSseCursor(String uri, String lastEventId) {
        stubValidUserSession();
        MockServerHttpRequest.BaseBuilder<?> builder =
                MockServerHttpRequest.get(uri)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN);
        if (lastEventId != null) {
            builder.header("Last-Event-ID", lastEventId);
        }
        MockServerWebExchange exchange = MockServerWebExchange.from(builder.build());
        AtomicBoolean chained = new AtomicBoolean();

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertError(
                exchange,
                HttpStatus.BAD_REQUEST,
                GatewayErrorCode.GATEWAY_SSE_CURSOR_INVALID,
                null);
        assertThat(chained).isFalse();
    }

    static Stream<Arguments> invalidSseRequests() {
        return Stream.of(
                Arguments.of("/api/ai/runs/run-1/events?afterSeq=", "1"),
                Arguments.of("/api/ai/runs/run-1/events?afterSeq=-1", "1"),
                Arguments.of("/api/ai/runs/run-1/events?afterSeq=abc", "1"),
                Arguments.of("/api/ai/runs/run-1/events?afterSeq=+1", "1"),
                Arguments.of(
                        "/api/ai/runs/run-1/events?afterSeq=9223372036854775808",
                        "1"),
                Arguments.of("/api/ai/runs/run-1/events", "-1"),
                Arguments.of("/api/ai/runs/run-1/events", "1.5"),
                Arguments.of("/api/ai/runs/run-1/events", ""));
    }

    @Test
    void streamsSseChunksThroughInOriginalOrderWithoutAggregation() {
        stubValidUserSession();
        String firstChunk = "event: delta\ndata: {\"seq\":1}\n\n";
        String secondChunk = "event: delta\ndata: {\"seq\":2}\n\n";
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ai/runs/run-1/events")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN)
                        .build());

        StepVerifier.create(filter.filter(exchange, current -> {
                    current.getResponse().getHeaders()
                            .setContentType(MediaType.TEXT_EVENT_STREAM);
                    DataBuffer first = current.getResponse()
                            .bufferFactory()
                            .wrap(firstChunk.getBytes(StandardCharsets.UTF_8));
                    DataBuffer second = current.getResponse()
                            .bufferFactory()
                            .wrap(secondChunk.getBytes(StandardCharsets.UTF_8));
                    return current.getResponse().writeWith(Flux.just(first, second));
                }))
                .verifyComplete();

        List<String> chunks = exchange.getResponse()
                .getBody()
                .map(buffer -> {
                    String value = buffer.toString(StandardCharsets.UTF_8);
                    DataBufferUtils.release(buffer);
                    return value;
                })
                .collectList()
                .block();
        assertThat(chunks).containsExactly(firstChunk, secondChunk);
        assertThat(exchange.getResponse().getHeaders().getContentType())
                .isEqualTo(MediaType.TEXT_EVENT_STREAM);
    }

    @Test
    void generatesUnique18DigitRequestIdsForEveryRequest() {
        MockServerWebExchange first = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/auth/ping").build());
        MockServerWebExchange second = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/auth/ping").build());

        forwardAndCapture(first);
        forwardAndCapture(second);

        String firstId = first.getResponse().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER);
        String secondId = second.getResponse().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER);
        assertThat(firstId).matches(REQUEST_ID_PATTERN);
        assertThat(secondId).matches(REQUEST_ID_PATTERN);
        assertThat(firstId).isNotEqualTo(secondId);
    }

    private void stubValidUserSession() {
        stubSession(TOKEN, rawUserSession(42L, 300L));
    }

    private void stubSession(String token, String rawSession) {
        when(valueOperations.get(BearerSessionKey.fromToken(token)))
                .thenReturn(Mono.just(rawSession));
    }

    private ServerWebExchange forwardAndCapture(MockServerWebExchange exchange) {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        StepVerifier.create(filter.filter(exchange, current -> {
                    forwarded.set(current);
                    return Mono.empty();
                }))
                .verifyComplete();
        assertThat(forwarded.get()).isNotNull();
        return forwarded.get();
    }

    private void assertError(
            MockServerWebExchange exchange,
            HttpStatus expectedStatus,
            GatewayErrorCode expectedCode,
            String expectedTid) {
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(expectedStatus);
        assertThat(exchange.getResponse().getHeaders().getFirst(
                GatewayEntryFilter.REQUEST_ID_HEADER))
                .matches(REQUEST_ID_PATTERN);
        assertThat(exchange.getResponse().getHeaders().getContentType())
                .isEqualTo(MediaType.APPLICATION_JSON);
        String body = exchange.getResponse().getBodyAsString().block();
        JsonNode json = OBJECT_MAPPER.readTree(body);
        assertThat(json.path("code").asString()).isEqualTo(expectedCode.code());
        assertThat(json.path("msg").asString()).isEqualTo(expectedCode.message());
        if (expectedTid == null) {
            assertThat(json.path("tid").asString())
                    .isEqualTo(exchange.getResponse().getHeaders().getFirst(
                            GatewayEntryFilter.REQUEST_ID_HEADER));
        } else {
            assertThat(json.path("tid").asString()).isEqualTo(expectedTid);
        }
    }

    private String rawUserSession(long subjectId, long expiresInSeconds) {
        return "{ \"subjectId\" : " + subjectId
                + ", \"subjectType\" : \"USER\""
                + ", \"roleCode\" : \"LEARNER\""
                + ", \"permissionVersion\" : 7"
                + ", \"displayName\" : \"alice\""
                + ", \"expiresAtEpochSecond\" : "
                + Instant.now().plusSeconds(expiresInSeconds).getEpochSecond()
                + " }";
    }

    private String rawGuestSession(long subjectId, long expiresInSeconds) {
        return "{ \"subjectId\" : " + subjectId
                + ", \"subjectType\" : \"GUEST\""
                + ", \"roleCode\" : \"GUEST\""
                + ", \"permissionVersion\" : 1"
                + ", \"displayName\" : \"游客\""
                + ", \"expiresAtEpochSecond\" : "
                + Instant.now().plusSeconds(expiresInSeconds).getEpochSecond()
                + " }";
    }

    private static String sessionJson(
            Long subjectId,
            String subjectType,
            Long expiresAt) {
        try {
            return OBJECT_MAPPER.writeValueAsString(BearerSession.builder()
                    .subjectId(subjectId)
                    .subjectType(subjectType)
                    .expiresAtEpochSecond(expiresAt)
                    .build());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String encodeSession(String rawSession) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(rawSession.getBytes(StandardCharsets.UTF_8));
    }

    private String idempotencyKey(
            String principal,
            String method,
            String canonicalPath,
            String idempotencyKey) {
        return GatewayEntryFilter.IDEMPOTENCY_KEY_PREFIX + DigestUtil.sha256Hex(
                principal + ":" + method + ":" + canonicalPath + ":" + idempotencyKey);
    }
}
