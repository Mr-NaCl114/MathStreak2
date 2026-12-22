package com.lods.gateway.domain.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 权限策略所需的精简领域值，避免策略直接读取完整认证主体。
 * 核心跳转：领域权限装配器 -> {@link AiPermissionPolicy}。
 */
@Getter
@AllArgsConstructor
public class AiPermissionEvaluation {

    private final String path;
    private final Set<String> permissions;
}
