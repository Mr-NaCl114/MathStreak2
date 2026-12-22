package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.model.user.UserStatus;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.session.VerifiedSession;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 会话验证原子规则：令牌生命周期、主体状态、权限版本与生效权限聚合。
 * 核心跳转：SessionApplicationService -> {@link SessionVerificationDomainService} -> Token/User/Guest/Permission 领域服务。
 */
@Service
@RequiredArgsConstructor
public class SessionVerificationDomainService {

    private final TokenDomainService tokenService;
    private final UserDomainService userService;
    private final GuestDomainService guestService;
    private final PermissionGrantDomainService permissionGrantService;

    public VerifiedSession verify(VerifyCommand command) {
        AuthToken token = tokenService.findByHashAndType(
                new TokenDomainService.FindTokenCommand(command.getTokenHash(), TokenType.ACCESS));
        if (token == null || token.getStatus() != TokenStatus.ACTIVE) {
            throw new BizException(AuthErrorCode.AUTH_SESSION_INVALID);
        }
        if (token.getExpiresAt().isBefore(command.getNow())) {
            throw new BizException(AuthErrorCode.AUTH_SESSION_EXPIRED);
        }

        String displayName;
        if (token.getSubjectType() == SubjectType.USER) {
            AuthUser user = userService.findById(token.getSubjectId());
            if (user == null || user.getStatus() != UserStatus.ACTIVE) {
                throw new BizException(AuthErrorCode.AUTH_ACCOUNT_UNAVAILABLE);
            }
            if (!user.getPermissionVersion().equals(token.getPermissionVersion())) {
                throw new BizException(AuthErrorCode.AUTH_SESSION_INVALID);
            }
            displayName = user.getNickname();
        } else {
            GuestIdentity guest = guestService.findById(token.getSubjectId());
            if (!guestService.isUsable(
                    new GuestDomainService.UsabilityCommand(guest, command.getNow()))) {
                throw new BizException(AuthErrorCode.AUTH_GUEST_INVALID);
            }
            displayName = "游客";
        }

        Long userId = token.getSubjectType() == SubjectType.USER ? token.getSubjectId() : null;
        Set<String> permissions = permissionGrantService.effectivePermissions(
                new PermissionGrantDomainService.EffectivePermissionsQuery(
                        userId, token.getRoleCode(), token.getPermissionVersion(),
                        command.getPermissionCacheTtl()));

        VerifiedSession session = new VerifiedSession();
        session.setSubjectId(token.getSubjectId());
        session.setSubjectType(token.getSubjectType());
        session.setRoleCode(token.getRoleCode());
        session.setPermissionVersion(token.getPermissionVersion());
        session.setJti(token.getJti());
        session.setDisplayName(displayName);
        session.setPermissions(permissions);
        return session;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerifyCommand {

        private String tokenHash;
        private LocalDateTime now;
        private Duration permissionCacheTtl;
    }
}
