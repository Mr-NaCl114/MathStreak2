package com.lods.authentication.application;

import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthToken;
import com.lods.authentication.domain.model.AuthUser;
import com.lods.authentication.domain.model.GuestIdentity;
import com.lods.authentication.domain.service.GuestDomainService;
import com.lods.authentication.domain.service.PermissionGrantDomainService;
import com.lods.authentication.domain.service.TokenDomainService;
import com.lods.authentication.domain.service.UserDomainService;
import com.lods.authentication.infrastructure.config.AuthProperties;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.infrastructure.security.JwtClaims;
import com.lods.authentication.infrastructure.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Set;

/**
 * 会话校验编排：验签、会话状态、权限版本三项校验，全部通过才产出安全上下文。
 * 供认证过滤器调用，表操作在 domain。
 */
@Service
@RequiredArgsConstructor
public class SessionApplicationService {

    private static final String ACCESS = "ACCESS";
    private static final String USER = "USER";
    private static final String ACTIVE = "ACTIVE";

    private final JwtProvider jwtProvider;
    private final TokenDomainService tokenService;
    private final UserDomainService userService;
    private final GuestDomainService guestService;
    private final PermissionGrantDomainService permissionGrantService;
    private final AuthProperties properties;

    public AuthPrincipal verify(String rawToken) {
        JwtClaims claims = jwtProvider.parse(rawToken);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        AuthToken token = tokenService.findByJtiAndType(claims.getJti(), ACCESS);
        if (token == null || !ACTIVE.equals(token.getStatus())) {
            throw BizException.unauthorized("会话已失效");
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw BizException.unauthorized("会话已过期");
        }

        String displayName;
        if (USER.equals(claims.getSubjectType())) {
            AuthUser user = userService.findById(claims.getSubjectId());
            if (user == null || !ACTIVE.equals(user.getStatus())) {
                throw BizException.unauthorized("账户不可用");
            }
            if (!Objects.equals(user.getPermissionVersion(), claims.getPermissionVersion())) {
                throw BizException.unauthorized("权限已变更，请重新登录");
            }
            displayName = user.getNickname();
        } else {
            GuestIdentity guest = guestService.findById(claims.getSubjectId());
            if (guest == null || !ACTIVE.equals(guest.getStatus())) {
                throw BizException.unauthorized("游客身份已失效");
            }
            if (guest.getExpiresAt().isBefore(now)) {
                throw BizException.unauthorized("游客身份已过期");
            }
            displayName = "游客";
        }

        Long userId = USER.equals(claims.getSubjectType()) ? claims.getSubjectId() : null;
        Set<String> permissions = permissionGrantService.effectivePermissions(
                userId, claims.getRoleCode(), claims.getPermissionVersion(),
                properties.permissionCacheTtl());

        return new AuthPrincipal(
                claims.getSubjectId(),
                claims.getSubjectType(),
                claims.getRoleCode(),
                claims.getPermissionVersion(),
                claims.getJti(),
                displayName,
                permissions);
    }
}
