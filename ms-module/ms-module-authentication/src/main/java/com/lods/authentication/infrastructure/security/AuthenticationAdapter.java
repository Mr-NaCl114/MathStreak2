package com.lods.authentication.infrastructure.security;

import com.lods.authentication.application.model.auth.AuthPolicy;
import com.lods.authentication.application.port.AuthenticationPort;
import com.lods.authentication.domain.port.CredentialMatcher;
import com.lods.authentication.infrastructure.assembler.InfrastructureAssembler;
import com.lods.authentication.infrastructure.config.AuthProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 认证基础设施适配器：集中提供口令匹配、随机令牌、摘要和运行策略。
 * 核心跳转：Application Port/CredentialMatcher -> {@link AuthenticationAdapter} -> OpaqueTokenProvider/PasswordHasher。
 */
@Component
@RequiredArgsConstructor
public class AuthenticationAdapter implements AuthenticationPort, CredentialMatcher {

    private final AuthProperties properties;
    private final OpaqueTokenProvider tokenProvider;
    private final InfrastructureAssembler assembler;

    @Override
    public AuthPolicy policy() {
        return assembler.toPolicy(properties);
    }

    @Override
    public String issueOpaqueToken() {
        return tokenProvider.issue();
    }

    @Override
    public String hashToken(String token) {
        return tokenProvider.hash(token);
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return PasswordHasher.matches(rawPassword, encodedPassword);
    }
}
