package com.lods.authentication.infrastructure.security;

import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.WebActor;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.auth.BearerSession;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationFilterTest {

    private final InterfaceAssembler assembler =
            Mappers.getMapper(InterfaceAssembler.class);
    private final JsonMapper objectMapper = new JsonMapper();
    private final AuthenticationFilter filter =
            new AuthenticationFilter(assembler, objectMapper);

    @Test
    void bridgesTrustedGatewayHeaderIntoWebAuthContext() throws Exception {
        BearerSession session = new BearerSession();
        session.setSubjectId(123456789012345678L);
        session.setSubjectType("USER");
        session.setRoleCode("SYSTEM_ADMIN");
        session.setPermissionVersion(3);
        session.setJti("jti-1");
        session.setDisplayName("管理员");
        session.setPermissions(Set.of("USER_VIEW", "GAME_PLAY"));
        session.setExpiresAtEpochSecond(1_900_000_000L);
        session.setTokenHash("a".repeat(64));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        request.addHeader(AuthenticationFilter.BEARER_SESSION_HEADER, encode(session));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<WebActor> captured = new AtomicReference<>();
        AtomicBoolean invoked = new AtomicBoolean();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            invoked.set(true);
            captured.set(WebAuthContext.get());
        });

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(invoked).isTrue();
        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().getSubjectId()).isEqualTo(123456789012345678L);
        assertThat(captured.get().getSubjectType()).isEqualTo(SubjectType.USER);
        assertThat(captured.get().getRoleCode()).isEqualTo("SYSTEM_ADMIN");
        assertThat(captured.get().getPermissions()).containsExactlyInAnyOrder(
                "USER_VIEW", "GAME_PLAY");
        assertThat(WebAuthContext.get()).isNull();
    }

    @Test
    void publicAuthEndpointWithoutHeaderPasses() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(invoked).isTrue();
        assertThat(WebAuthContext.get()).isNull();
    }

    @Test
    void missingGatewayHeaderDoesNotRepeatGatewayAuthentication() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(invoked).isTrue();
        assertThat(WebAuthContext.get()).isNull();
    }

    @Test
    void forgedOrMalformedGatewayHeaderIsRejected() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/me");
        request.addHeader(AuthenticationFilter.BEARER_SESSION_HEADER, "not-base64!");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("AUTH_SESSION_INVALID");
        assertThat(invoked).isFalse();
    }

    private String encode(BearerSession session) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                objectMapper.writeValueAsString(session).getBytes(StandardCharsets.UTF_8));
    }
}
