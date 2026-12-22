package com.lods.gateway.domain.model.authorization;

import com.lods.gateway.model.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 领域层 AI 权限判定结果。
 * 核心跳转：{@link AiPermissionPolicy} -> 应用鉴权装配器。
 */
@Getter
@AllArgsConstructor
public class AiPermissionDecision {

    private final Long subjectId;
    private final SubjectType subjectType;
    private final String roleCode;
    private final Integer permissionVersion;
    private final Set<String> requiredPermissions;
}
