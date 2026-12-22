package com.lods.gateway.domain.model.authorization;

import com.lods.gateway.domain.model.authorization.AuthenticatedPrincipal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 领域层 AI 权限判定入参。
 * 核心跳转：应用鉴权装配器 -> {@link AiPermissionPolicy}。
 */
@Getter
@AllArgsConstructor
public class AiPermissionCommand {

    private final String path;
    private final AuthenticatedPrincipal principal;
}
