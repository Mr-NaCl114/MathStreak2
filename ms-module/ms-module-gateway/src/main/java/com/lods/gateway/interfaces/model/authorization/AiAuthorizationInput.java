package com.lods.gateway.interfaces.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * WebFlux 鉴权过滤器解析出的接口层请求值对象。
 * 核心跳转：{@link AiAuthorizationFilter} -> 应用鉴权用例。
 */
@Getter
@AllArgsConstructor
public class AiAuthorizationInput {

    private final String path;
    private final String bearerToken;
    private final String requestId;
}
