package com.lods.authentication.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.security.BearerTokenResolver;
import com.lods.authentication.interfaces.model.auth.WebActor;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.error.ProjectException;
import com.lods.types.response.BaseResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Bearer 认证入口：只负责取令牌与写错误，校验逻辑在应用层编排。
 * 核心跳转：Servlet Filter -> {@link AuthenticationFilter} -> SessionApplicationService。
 */
@Component
@RequiredArgsConstructor
public class AuthenticationFilter extends OncePerRequestFilter {

    private static final List<String> WHITELIST = List.of(
            "/api/auth/guest",
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/ping",
            "/api/auth/infra");

    private final SessionApplicationService sessionService;
    private final InterfaceAssembler interfaceAssembler;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/actuator")
                || uri.equals("/internal/auth/introspect")
                || WHITELIST.contains(uri);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            WebActor actor = authenticate(request);
            WebAuthContext.set(actor);
            request.setAttribute(WebAuthContext.ATTRIBUTE, actor);
            filterChain.doFilter(request, response);
        } catch (ProjectException e) {
            writeError(response, e);
        } finally {
            WebAuthContext.clear();
        }
    }

    private WebActor authenticate(HttpServletRequest request) {
        return interfaceAssembler.toWebActor(sessionService.verify(
                new SessionApplicationService.AccessTokenCommand(
                        BearerTokenResolver.resolve(
                                request.getHeader(HttpHeaders.AUTHORIZATION)))));
    }

    private void writeError(HttpServletResponse response, ProjectException e) throws IOException {
        response.setStatus(e.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                BaseResponse.failure(e.getErrorCode(), e.getMessage(), "")));
    }
}
