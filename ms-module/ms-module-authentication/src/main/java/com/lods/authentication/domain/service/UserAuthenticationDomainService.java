package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.user.UserStatus;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.port.CredentialMatcher;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 账号登录的原子规则：锁定、凭证、账户状态、失败计数和成功登录信息更新。
 * 核心跳转：AuthApplicationService -> {@link UserAuthenticationDomainService} -> 用户/登录计数领域服务。
 */
@Service
@RequiredArgsConstructor
public class UserAuthenticationDomainService {

    private final UserDomainService userService;
    private final LoginAttemptDomainService loginAttemptService;
    private final CredentialMatcher credentialMatcher;

    public AuthenticationResult authenticate(AuthenticateCommand command) {
        if (loginAttemptService.locked(new LoginAttemptDomainService.LockCheck(
                command.getUsername(), command.getMaxFailures()))) {
            throw new BizException(AuthErrorCode.AUTH_LOGIN_LOCKED);
        }

        AuthUser user = userService.findByUsername(command.getUsername());
        boolean credentialsMatch = user != null
                && user.getStatus() == UserStatus.ACTIVE
                && credentialMatcher.matches(command.getPassword(), user.getPasswordHash());
        if (!credentialsMatch) {
            loginAttemptService.recordFailure(new LoginAttemptDomainService.RecordFailureCommand(
                    command.getUsername(), command.getLockDuration()));
            return new AuthenticationResult(false, user, "BAD_CREDENTIAL");
        }

        loginAttemptService.reset(command.getUsername());
        user.setLastLoginAt(command.getNow());
        user.setLastLoginIp(command.getClientIp());
        userService.update(user);
        return new AuthenticationResult(true, user, null);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthenticateCommand {

        private String username;
        private String password;
        private String clientIp;
        private int maxFailures;
        private Duration lockDuration;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthenticationResult {

        private boolean authenticated;
        private AuthUser user;
        private String failureReason;
    }
}
