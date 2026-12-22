package com.lods.gateway.application.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 完整 AI 鉴权用例结果，包含可信身份、所需权限和请求标识。
 * 核心跳转：{@link AiAuthorizationApplicationService} -> 接口层响应组装。
 */
@Getter
@AllArgsConstructor
public class AiAuthorizationResult {

    private final AiAuthorizationIdentity identity;
    private final Set<String> requiredPermissions;
    private final String requestId;
}
