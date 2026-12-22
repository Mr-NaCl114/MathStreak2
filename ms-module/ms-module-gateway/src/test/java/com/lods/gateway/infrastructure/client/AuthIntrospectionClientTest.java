package com.lods.gateway.infrastructure.client;

import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.infrastructure.assembler.AuthenticationIntrospectionAssembler;
import com.lods.gateway.infrastructure.config.GatewayAuthProperties;
import com.lods.types.error.ProjectException;
import com.lods.util.InternalAuthMaterial;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AuthIntrospectionClientTest {

    @Test
    void sendsBearerAndInternalSharedKey() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        WebClient webClient = WebClient.builder()
                .exchangeFunction(request -> {
                    captured.set(request);
                    return Mono.just(ClientResponse.create(HttpStatus.OK)
                            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                            .body("""
                                    {
                                      "code": "0",
                                      "msg": "success",
                                      "tid": "",
                                      "data": {
                                        "subjectId": 42,
                                        "subjectType": "USER",
                                        "roleCode": "ANSWERER",
                                        "permissionVersion": 7,
                                        "permissions": ["AI_SOLUTION_USE"]
                                      }
                                    }
                                    """)
                            .build());
                })
                .build();
        AuthIntrospectionClient client = client(webClient);

        StepVerifier.create(client.introspect("access-token"))
                .assertNext(snapshot -> {
                    assertThat(snapshot.getSubjectId()).isEqualTo(42L);
                    assertThat(snapshot.getPermissions()).containsExactly("AI_SOLUTION_USE");
                })
                .verifyComplete();

        assertThat(captured.get().headers().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer access-token");
        assertThat(captured.get().headers().getFirst(
                AuthIntrospectionClient.INTERNAL_AUTH_KEY_HEADER))
                .isEqualTo(InternalAuthMaterial.internalAuthKey());
    }

    @Test
    void mapsAuthenticationRejectionToGatewayErrorCode() {
        AuthIntrospectionClient client = client(
                WebClient.builder()
                        .exchangeFunction(request -> Mono.just(
                                ClientResponse.create(HttpStatus.UNAUTHORIZED).build()))
                        .build());

        StepVerifier.create(client.introspect("access-token"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(AuthIntrospectionException.class)
                        .extracting(ProjectException.class::cast)
                        .extracting(ProjectException::getErrorCode)
                        .isEqualTo(GatewayErrorCode.GATEWAY_ACCESS_TOKEN_INVALID))
                .verify();
    }

    @Test
    void rejectsMissingBearerBeforeNetworkCall() {
        AuthIntrospectionClient client = client(
                WebClient.builder()
                        .exchangeFunction(request -> {
                            throw new AssertionError("缺少访问令牌时不应发起调用");
                        })
                        .build());

        StepVerifier.create(client.introspect(""))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(AuthIntrospectionException.class)
                        .extracting(ProjectException.class::cast)
                        .extracting(ProjectException::getErrorCode)
                        .isEqualTo(GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING))
                .verify();
    }

    @Test
    void mapsIncompleteAuthenticationSnapshotToGatewayErrorCode() {
        WebClient webClient = WebClient.builder()
                .exchangeFunction(request -> Mono.just(
                        ClientResponse.create(HttpStatus.OK)
                                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                                .body("""
                                        {
                                          "code": "0",
                                          "msg": "success",
                                          "tid": "",
                                          "data": {
                                            "subjectId": 42,
                                            "subjectType": "USER",
                                            "permissionVersion": 7,
                                            "permissions": ["AI_SOLUTION_USE"]
                                          }
                                        }
                                        """)
                                .build()))
                .build();
        AuthIntrospectionClient client = client(webClient);

        StepVerifier.create(client.introspect("access-token"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProjectException.class)
                        .extracting(ProjectException.class::cast)
                        .extracting(ProjectException::getErrorCode)
                        .isEqualTo(GatewayErrorCode.GATEWAY_AUTH_SNAPSHOT_INVALID))
                .verify();
    }

    private GatewayAuthProperties properties() {
        return new GatewayAuthProperties(
                "http://authentication.test/internal/auth/introspect",
                Duration.ofSeconds(2),
                List.of());
    }

    private AuthIntrospectionClient client(WebClient webClient) {
        return new AuthIntrospectionClient(
                webClient,
                properties(),
                Mappers.getMapper(AuthenticationIntrospectionAssembler.class));
    }
}
