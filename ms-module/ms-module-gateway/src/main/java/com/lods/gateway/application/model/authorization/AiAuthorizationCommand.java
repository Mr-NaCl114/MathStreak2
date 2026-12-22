package com.lods.gateway.application.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 网关 AI 鉴权用例入参。
 * 核心跳转：接口鉴权过滤器 -> {@link AiAuthorizationApplicationService}。
 */
@Getter
@AllArgsConstructor
public class AiAuthorizationCommand {

    private final String path;
    private final String bearerToken;
    private final String requestId;
}
