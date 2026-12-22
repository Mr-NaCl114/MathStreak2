package com.lods.gateway.interfaces.filter;

import com.lods.gateway.application.assembler.AiAuthorizationApplicationAssembler;
import com.lods.gateway.application.port.AuthenticationIntrospector;
import com.lods.gateway.application.service.authorization.AiAuthorizationApplicationService;
import com.lods.gateway.application.model.authorization.AuthenticationSnapshot;
import com.lods.gateway.domain.assembler.AiPermissionDomainAssembler;
import com.lods.gateway.domain.service.AiPermissionPolicy;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.infrastructure.client.AuthIntrospectionClient;
import com.lods.gateway.infrastructure.client.AuthIntrospectionException;
import com.lods.gateway.interfaces.assembler.AiAuthorizationInterfaceAssembler;
import com.lods.gateway.model.SubjectType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiAuthorizationFilterTest {

    private final AuthenticationIntrospector introspector = mock(AuthenticationIntrospector.class);
    private final AiAuthorizationFilter filter = new AiAuthorizationFilter(
            new AiAuthorizationApplicationService(
                    introspector,
                    new AiPermissionPolicy(
                            Mappers.getMapper(AiPermissionDomainAssembler.class)),
                    Mappers.getMapper(AiAuthorizationApplicationAssembler.class)),
            Mappers.getMapper(AiAuthorizationInterfaceAssembler.class),
            JsonMapper.builder().build());

    @Test
    void rejectsMissingBearerTokenWithJson() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/solutions")
                        .header("X-Request-Id", "request-401")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"code\":\"GATEWAY_ACCESS_TOKEN_MISSING\"")
                .contains("\"msg\":\"缺少或无法解析访问令牌\"")
                .contains("\"tid\":\"request-401\"");
        verifyNoInteractions(introspector);
    }

    @Test
    void cleansForgedHeadersAndInjectsTrustedIdentity() {
        AuthenticationSnapshot snapshot = snapshot(Set.of(AiPermissionPolicy.AI_SOLUTION_USE));
        when(introspector.introspect("valid-token")).thenReturn(Mono.just(snapshot));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = exchange -> {
            forwarded.set(exchange);
            return Mono.empty();
        };
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/solutions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .header("X-Request-Id", "request-ok")
                        .header(AuthIntrospectionClient.INTERNAL_AUTH_KEY_HEADER, "forged-key")
                        .header("X-MS-User-Id", "999")
                        .header("X-MS-Role-Code", "SYSTEM_ADMIN")
                        .header("x-ms-forged", "bad")
                        .build());

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        HttpHeaders headers = forwarded.get().getRequest().getHeaders();
        assertThat(headers.getFirst(AiAuthorizationFilter.USER_ID_HEADER)).isEqualTo("42");
        assertThat(headers.getFirst(AiAuthorizationFilter.SUBJECT_TYPE_HEADER)).isEqualTo("USER");
        assertThat(headers.getFirst(AiAuthorizationFilter.ROLE_CODE_HEADER)).isEqualTo("ANSWERER");
        assertThat(headers.getFirst(AiAuthorizationFilter.PERMISSION_VERSION_HEADER)).isEqualTo("7");
        assertThat(headers.getFirst(AiAuthorizationFilter.REQUEST_ID_HEADER)).isEqualTo("request-ok");
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
        assertThat(headers.getFirst(AuthIntrospectionClient.INTERNAL_AUTH_KEY_HEADER)).isNull();
        assertThat(headers.getFirst("x-ms-forged")).isNull();
        verify(introspector).introspect("valid-token");
    }

    @Test
    void adminRouteRequiresConfigPermission() {
        AuthenticationSnapshot snapshot = snapshot(Set.of(AiPermissionPolicy.AI_SOLUTION_USE));
        when(introspector.introspect("valid-token")).thenReturn(Mono.just(snapshot));
        AtomicBoolean chained = new AtomicBoolean();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/admin/prompts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(chained).isFalse();
    }

    @Test
    void matrixParameterCannotBypassAiAuthentication() {
        AtomicBoolean chained = new AtomicBoolean();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai;x/admin/providers").build());

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(chained).isFalse();
        verifyNoInteractions(introspector);
    }

    @Test
    void matrixParameterCannotDowngradeAdminPermission() {
        AuthenticationSnapshot snapshot = snapshot(Set.of(AiPermissionPolicy.AI_SOLUTION_USE));
        when(introspector.introspect("valid-token")).thenReturn(Mono.just(snapshot));
        AtomicBoolean chained = new AtomicBoolean();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/admin;x/providers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> {
                    chained.set(true);
                    return Mono.empty();
                }))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(chained).isFalse();
        verify(introspector).introspect("valid-token");
    }

    @Test
    void translatesIntrospectionFailureToUnifiedJson() {
        when(introspector.introspect("expired-token")).thenReturn(Mono.error(
                new AuthIntrospectionException(
                        GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID)));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/solutions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer expired-token")
                        .build());

        StepVerifier.create(filter.filter(exchange, ignored -> Mono.empty()))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"code\":\"GATEWAY_ACCESS_TOKEN_INVALID\"");
    }

    @Test
    void translatesDownstreamErrorToUnifiedJson() {
        AuthenticationSnapshot snapshot = snapshot(Set.of(AiPermissionPolicy.AI_SOLUTION_USE));
        when(introspector.introspect("valid-token")).thenReturn(Mono.just(snapshot));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/ai/solutions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .build());

        StepVerifier.create(filter.filter(exchange,
                        ignored -> Mono.error(new IllegalStateException("agent unavailable"))))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"code\":\"GATEWAY_DOWNSTREAM_UNAVAILABLE\"");
    }

    @Test
    void leavesNonAiRoutesUntouched() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/game/state").build());

        StepVerifier.create(filter.filter(exchange, current -> {
                    forwarded.set(current);
                    return Mono.empty();
                }))
                .verifyComplete();

        ServerHttpRequest request = forwarded.get().getRequest();
        assertThat(request.getPath().value()).isEqualTo("/api/game/state");
        verifyNoInteractions(introspector);
    }

    private AuthenticationSnapshot snapshot(Set<String> permissions) {
        return new AuthenticationSnapshot(42L, SubjectType.USER, "ANSWERER", 7, permissions);
    }
}
