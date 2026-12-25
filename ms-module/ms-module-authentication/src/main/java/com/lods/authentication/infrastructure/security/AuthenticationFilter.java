package com.lods.authentication.infrastructure.security;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.WebActor;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectException;
import com.lods.types.response.BaseResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 可信 Gateway 上下文桥接：解码下游会话头并写入 WebAuthContext，不重复查询数据库。
 * 核心跳转：Gateway X-MS-Bearer-Session -> {@link AuthenticationFilter} -> WebAuthContext。
 */
@Component
@RequiredArgsConstructor
public class AuthenticationFilter extends OncePerRequestFilter {

    public static final String BEARER_SESSION_HEADER = "X-MS-Bearer-Session";

    private final InterfaceAssembler interfaceAssembler;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String encodedSession = request.getHeader(BEARER_SESSION_HEADER);
        if (!StringUtils.hasText(encodedSession)) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            WebActor actor = authenticate(encodedSession);
            WebAuthContext.set(actor);
            request.setAttribute(WebAuthContext.ATTRIBUTE, actor);
            filterChain.doFilter(request, response);
        } catch (ProjectException e) {
            writeError(response, e);
        } finally {
            WebAuthContext.clear();
        }
    }

    private WebActor authenticate(String encodedSession) {
        try {
            byte[] payload = Base64.getUrlDecoder().decode(encodedSession);
            BearerSession session = objectMapper.readValue(payload, BearerSession.class);
            return interfaceAssembler.toWebActor(session);
        } catch (BizException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new BizException(AuthErrorCode.AUTH_SESSION_INVALID);
        }
    }

    private void writeError(HttpServletResponse response, ProjectException e) throws IOException {
        response.setStatus(e.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                BaseResponse.failure(e.getErrorCode(), e.getMessage(), "")));
    }
}
