package com.lods.authentication.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lods.authentication.application.SessionApplicationService;
import com.lods.authentication.domain.exception.BizException;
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
 */
@Component
@RequiredArgsConstructor
public class AuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";
    private static final List<String> WHITELIST = List.of(
            "/api/auth/guest",
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/ping",
            "/api/auth/infra");

    private final SessionApplicationService sessionService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/actuator") || WHITELIST.contains(uri);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            AuthPrincipal principal = authenticate(request);
            AuthContext.set(principal);
            request.setAttribute(AuthContext.ATTRIBUTE, principal);
            filterChain.doFilter(request, response);
        } catch (BizException e) {
            writeError(response, e);
        } finally {
            AuthContext.clear();
        }
    }

    private AuthPrincipal authenticate(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            throw BizException.unauthorized("缺少访问令牌");
        }
        return sessionService.verify(header.substring(BEARER.length()));
    }

    private void writeError(HttpServletResponse response, BizException e) throws IOException {
        response.setStatus(e.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                BaseResponse.failure(e.getCode(), e.getMessage(), "")));
    }
}
