package com.lods.gateway.domain.service;

import com.lods.gateway.domain.model.authorization.AiPermissionCommand;
import com.lods.gateway.domain.model.authorization.AiPermissionDecision;
import com.lods.gateway.domain.model.authorization.AiPermissionEvaluation;

import com.lods.gateway.domain.assembler.AiPermissionDomainAssembler;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.types.error.ProjectException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 将 AI 路由映射为数据库可扩展的权限码。
 * 核心跳转：{@link com.lods.gateway.application.service.authorization.AiAuthorizationApplicationService}
 * -> {@link AiPermissionDecision}。
 */
@Component
@RequiredArgsConstructor
public class AiPermissionPolicy {

    public static final String AI_CONFIG_MANAGE = "AI_CONFIG_MANAGE";
    public static final String AI_SOLUTION_USE = "AI_SOLUTION_USE";

    private static final String AI_PATH = "/api/ai";
    private static final String AI_PREFIX = "/api/ai/";
    private static final String AI_ADMIN_PATH = "/api/ai/admin";

    private final AiPermissionDomainAssembler assembler;

    public AiPermissionDecision authorize(AiPermissionCommand command) {
        AiPermissionEvaluation evaluation = assembler.toEvaluation(command);
        Set<String> requiredPermissions = requiredPermissions(evaluation.getPath());
        if (evaluation.getPermissions().stream().noneMatch(requiredPermissions::contains)) {
            throw new ProjectException(GatewayErrorCode.GATEWAY_AI_PERMISSION_DENIED);
        }
        return new AiPermissionDecision(
                command.getPrincipal().getSubjectId(),
                command.getPrincipal().getSubjectType(),
                command.getPrincipal().getRoleCode(),
                command.getPrincipal().getPermissionVersion(),
                requiredPermissions);
    }

    public Set<String> requiredPermissions(String path) {
        if (AI_ADMIN_PATH.equals(path) || path.startsWith(AI_ADMIN_PATH + "/")) {
            return Set.of(AI_CONFIG_MANAGE);
        }
        if (!AI_PATH.equals(path) && !path.startsWith(AI_PREFIX)) {
            throw new ProjectException(GatewayErrorCode.GATEWAY_AI_ROUTE_INVALID);
        }
        return Set.of(AI_SOLUTION_USE);
    }
}
