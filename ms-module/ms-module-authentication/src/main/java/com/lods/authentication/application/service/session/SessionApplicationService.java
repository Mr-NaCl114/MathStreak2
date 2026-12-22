package com.lods.authentication.application.service.session;

import com.lods.authentication.application.assembler.DomainAssembler;
import com.lods.authentication.application.model.auth.AuthPolicy;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.application.port.AuthenticationPort;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.service.SessionVerificationDomainService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * 会话校验用例编排：令牌摘要转换、domain 验证与结果转换。
 * 核心跳转：AuthenticationFilter/InternalAuthController -> {@link SessionApplicationService} -> SessionVerificationDomainService。
 */
@Service
@RequiredArgsConstructor
public class SessionApplicationService {

    private final AuthenticationPort authenticationPort;
    private final SessionVerificationDomainService sessionDomainService;
    private final DomainAssembler domainAssembler;

    public SessionResult verify(AccessTokenCommand command) {
        if (command.getRawToken() == null || command.getRawToken().isBlank()) {
            throw new BizException(AuthErrorCode.AUTH_ACCESS_TOKEN_REQUIRED);
        }
        AuthPolicy policy = authenticationPort.policy();
        return domainAssembler.toResult(sessionDomainService.verify(
                domainAssembler.toDomain(new VerifySessionInput(
                        authenticationPort.hashToken(command.getRawToken()),
                        LocalDateTime.now(ZoneOffset.UTC),
                        policy.getPermissionCacheTtl()))));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccessTokenCommand {

        private String rawToken;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerifySessionInput {

        private String tokenHash;
        private LocalDateTime now;
        private Duration permissionCacheTtl;
    }
}
