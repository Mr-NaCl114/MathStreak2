package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.token.*;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.user.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 刷新令牌轮换原子规则：有效状态、过期、主体状态、重放检测与一次性消费。
 * 核心跳转：AuthApplicationService -> {@link RefreshTokenDomainService} -> Token/User/Guest 领域服务。
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenDomainService {

    private static final String GUEST_ROLE_CODE = "GUEST";

    private final TokenDomainService tokenService;
    private final UserDomainService userService;
    private final GuestDomainService guestService;

    public RefreshContext consume(ConsumeCommand command) {
        AuthToken current = tokenService.findByHashAndType(
                new TokenDomainService.FindTokenCommand(command.getTokenHash(), TokenType.REFRESH));
        if (current == null) {
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }
        if (current.getStatus() == TokenStatus.USED) {
            revokeFamily(current.getFamilyId(), command.getNow());
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }
        if (current.getStatus() != TokenStatus.ACTIVE) {
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }
        if (current.getExpiresAt().isBefore(command.getNow())) {
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        String roleCode;
        int permissionVersion;
        if (current.getSubjectType() == SubjectType.USER) {
            AuthUser user = userService.findById(current.getSubjectId());
            if (user == null || user.getStatus() != UserStatus.ACTIVE) {
                invalidateSubject(SubjectType.USER, current.getSubjectId(), command.getNow());
                throw new BizException(AuthErrorCode.AUTH_ACCOUNT_UNAVAILABLE);
            }
            roleCode = user.getRoleCode();
            permissionVersion = user.getPermissionVersion();
        } else {
            GuestIdentity guest = guestService.findById(current.getSubjectId());
            if (!guestService.isUsable(
                    new GuestDomainService.UsabilityCommand(guest, command.getNow()))) {
                invalidateSubject(SubjectType.GUEST, current.getSubjectId(), command.getNow());
                throw new BizException(AuthErrorCode.AUTH_GUEST_INVALID);
            }
            roleCode = GUEST_ROLE_CODE;
            permissionVersion = 0;
        }

        if (!tokenService.markUsedIfActive(new TokenDomainService.MarkUsedCommand(
                current.getId(), command.getNow()))) {
            revokeFamily(current.getFamilyId(), command.getNow());
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }
        return new RefreshContext(current, roleCode, permissionVersion);
    }

    private void revokeFamily(String familyId, LocalDateTime now) {
        tokenService.revokeFamily(new TokenDomainService.RevokeFamilyCommand(
                familyId, RevokeReason.REUSE_DETECTED, now));
    }

    private void invalidateSubject(SubjectType subjectType, Long subjectId,
                                   LocalDateTime now) {
        TokenDomainService.RevokeSubjectCommand command =
                new TokenDomainService.RevokeSubjectCommand(
                        subjectType, subjectId, RevokeReason.ACCOUNT_UNAVAILABLE, now);
        tokenService.revokeAccessBySubject(command);
        tokenService.revokeRefreshBySubject(command);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConsumeCommand {

        private String tokenHash;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshContext {

        private AuthToken current;
        private String roleCode;
        private int permissionVersion;
    }
}
