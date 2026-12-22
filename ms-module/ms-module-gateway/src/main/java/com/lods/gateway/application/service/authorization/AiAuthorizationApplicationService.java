package com.lods.gateway.application.service.authorization;

import com.lods.gateway.application.model.authorization.AiAuthorizationCommand;
import com.lods.gateway.application.model.authorization.AiAuthorizationContext;
import com.lods.gateway.application.model.authorization.AiAuthorizationResult;

import com.lods.gateway.application.assembler.AiAuthorizationApplicationAssembler;
import com.lods.gateway.application.port.AuthenticationIntrospector;
import com.lods.gateway.domain.model.authorization.AiPermissionDecision;
import com.lods.gateway.domain.service.AiPermissionPolicy;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.types.error.ProjectException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

/**
 * 编排 AI 路由认证、领域权限判定与可信身份结果汇总。
 * 核心跳转：{@link AuthenticationIntrospector} -> {@link AiPermissionPolicy}
 * -> {@link AiAuthorizationResult}。
 */
@Service
@RequiredArgsConstructor
public class AiAuthorizationApplicationService {

    private final AuthenticationIntrospector authenticationIntrospector;
    private final AiPermissionPolicy permissionPolicy;
    private final AiAuthorizationApplicationAssembler assembler;

    public Mono<AiAuthorizationResult> authorize(AiAuthorizationCommand command) {
        if (!StringUtils.hasText(command.getBearerToken())) {
            return Mono.error(new ProjectException(GatewayErrorCode.GATEWAY_ACCESS_TOKEN_MISSING));
        }

        return authenticationIntrospector.introspect(command.getBearerToken())
                .map(authentication -> {
                    AiAuthorizationContext context =
                            new AiAuthorizationContext(command.getPath(), authentication);
                    AiPermissionDecision decision = permissionPolicy.authorize(
                            assembler.toDomainCommand(context));
                    return new AiAuthorizationResult(
                            assembler.toIdentity(decision),
                            decision.getRequiredPermissions(),
                            command.getRequestId());
                });
    }
}
