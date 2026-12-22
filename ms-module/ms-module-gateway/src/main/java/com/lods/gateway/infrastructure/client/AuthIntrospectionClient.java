package com.lods.gateway.infrastructure.client;

import com.lods.gateway.application.port.AuthenticationIntrospector;
import com.lods.gateway.application.model.authorization.AuthenticationSnapshot;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.infrastructure.assembler.AuthenticationIntrospectionAssembler;
import com.lods.gateway.infrastructure.config.GatewayAuthProperties;
import com.lods.gateway.infrastructure.model.authorization.AuthIntrospectionEnvelope;
import com.lods.types.error.ProjectException;
import com.lods.util.InternalAuthMaterial;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * 调用 Authentication 内部认证端点。
 * 核心跳转：{@link com.lods.gateway.application.port.AuthenticationIntrospector}
 * -> Authentication 内部认证端点。
 */
public class AuthIntrospectionClient implements AuthenticationIntrospector {

    public static final String INTERNAL_AUTH_KEY_HEADER = "X-Internal-Auth-Key";

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String SUCCESS_CODE = "0";

    private final WebClient webClient;
    private final GatewayAuthProperties properties;
    private final AuthenticationIntrospectionAssembler assembler;

    public AuthIntrospectionClient(
            WebClient webClient,
            GatewayAuthProperties properties,
            AuthenticationIntrospectionAssembler assembler) {
        this.webClient = webClient;
        this.properties = properties;
        this.assembler = assembler;
    }

    @Override
    public Mono<AuthenticationSnapshot> introspect(String bearerToken) {
        if (!StringUtils.hasText(bearerToken)) {
            return Mono.error(new AuthIntrospectionException(
                    GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING));
        }

        return webClient.post()
                .uri(properties.introspectUrl())
                .accept(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + bearerToken)
                .header(INTERNAL_AUTH_KEY_HEADER, InternalAuthMaterial.internalAuthKey())
                .exchangeToMono(response -> {
                    HttpStatus status = HttpStatus.resolve(response.statusCode().value());
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(AuthIntrospectionEnvelope.class)
                                .map(this::toSnapshot);
                    }
                    if (status == HttpStatus.UNAUTHORIZED) {
                        return response.releaseBody().then(
                                Mono.error(new AuthIntrospectionException(
                                        GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID)));
                    }
                    if (status == HttpStatus.FORBIDDEN) {
                        return response.releaseBody().then(
                                Mono.error(new AuthIntrospectionException(
                                        GatewayErrorCode.GATEWAY_AUTH_FORBIDDEN)));
                    }
                    return response.releaseBody().then(
                            Mono.error(new AuthIntrospectionException(
                                    GatewayErrorCode.GATEWAY_AUTH_UNAVAILABLE)));
                })
                .onErrorMap(error -> error instanceof ProjectException
                        ? error
                        : new AuthIntrospectionException(
                                GatewayErrorCode.GATEWAY_AUTH_UNAVAILABLE, error));
    }

    private AuthenticationSnapshot toSnapshot(AuthIntrospectionEnvelope envelope) {
        if (envelope == null
                || !SUCCESS_CODE.equals(envelope.getCode())
                || envelope.getData() == null) {
            throw new AuthIntrospectionException(
                    GatewayErrorCode.GATEWAY_AUTH_RESPONSE_INVALID);
        }

        AuthenticationSnapshot snapshot = assembler.toSnapshot(envelope.getData());
        if (snapshot.getSubjectId() == null
                || snapshot.getSubjectType() == null
                || !StringUtils.hasText(snapshot.getRoleCode())
                || snapshot.getPermissionVersion() == null
                || snapshot.getPermissions() == null) {
            throw new AuthIntrospectionException(
                    GatewayErrorCode.GATEWAY_AUTH_SNAPSHOT_INVALID);
        }
        return snapshot;
    }
}
