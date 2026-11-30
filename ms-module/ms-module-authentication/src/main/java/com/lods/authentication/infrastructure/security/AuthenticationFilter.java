package com.lods.authentication.infrastructure.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lods.authentication.application.PermissionService;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthToken;
import com.lods.authentication.domain.model.AuthUser;
import com.lods.authentication.domain.model.GuestIdentity;
import com.lods.authentication.repo.AuthTokenMapper;
import com.lods.authentication.repo.AuthUserMapper;
import com.lods.authentication.repo.GuestIdentityMapper;
import com.lods.types.response.BaseResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Bearer 认证入口：验签、会话状态、权限版本三项校验，全部通过才写入安全上下文。
 */
@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";
    private static final List<String> WHITELIST = List.of(
            "/api/auth/guest",
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/ping",
            "/api/auth/infra");

    private final JwtProvider jwtProvider;
    private final AuthTokenMapper tokenMapper;
    private final AuthUserMapper userMapper;
    private final GuestIdentityMapper guestMapper;
    private final PermissionService permissionService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthenticationFilter(JwtProvider jwtProvider,
                                AuthTokenMapper tokenMapper,
                                AuthUserMapper userMapper,
                                GuestIdentityMapper guestMapper,
                                PermissionService permissionService) {
        this.jwtProvider = jwtProvider;
        this.tokenMapper = tokenMapper;
        this.userMapper = userMapper;
        this.guestMapper = guestMapper;
        this.permissionService = permissionService;
    }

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

        JwtClaims claims = jwtProvider.parse(header.substring(BEARER.length()));

        AuthToken token = tokenMapper.selectOne(new LambdaQueryWrapper<AuthToken>()
                .eq(AuthToken::getJti, claims.getJti())
                .eq(AuthToken::getTokenType, "ACCESS"));
        if (token == null || !"ACTIVE".equals(token.getStatus())) {
            throw BizException.unauthorized("会话已失效");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now(ZoneOffset.UTC))) {
            throw BizException.unauthorized("会话已过期");
        }

        String displayName;
        if ("USER".equals(claims.getSubjectType())) {
            AuthUser user = userMapper.selectById(claims.getSubjectId());
            if (user == null || !"ACTIVE".equals(user.getStatus())) {
                throw BizException.unauthorized("账户不可用");
            }
            if (!Objects.equals(user.getPermissionVersion(), claims.getPermissionVersion())) {
                throw BizException.unauthorized("权限已变更，请重新登录");
            }
            displayName = user.getNickname();
        } else {
            GuestIdentity guest = guestMapper.selectById(claims.getSubjectId());
            if (guest == null || !"ACTIVE".equals(guest.getStatus())) {
                throw BizException.unauthorized("游客身份已失效");
            }
            if (guest.getExpiresAt().isBefore(LocalDateTime.now(ZoneOffset.UTC))) {
                throw BizException.unauthorized("游客身份已过期");
            }
            displayName = "游客";
        }

        Long userId = "USER".equals(claims.getSubjectType()) ? claims.getSubjectId() : null;
        Set<String> permissions = permissionService.effectivePermissions(
                userId, claims.getRoleCode(), claims.getPermissionVersion());

        return new AuthPrincipal(
                claims.getSubjectId(),
                claims.getSubjectType(),
                claims.getRoleCode(),
                claims.getPermissionVersion(),
                claims.getJti(),
                displayName,
                permissions);
    }

    private void writeError(HttpServletResponse response, BizException e) throws IOException {
        response.setStatus(e.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                BaseResponse.failure(e.getCode(), e.getMessage(), "")));
    }
}
