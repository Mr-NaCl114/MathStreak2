package com.lods.gateway.interfaces.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 接口层可信身份与请求标识集合。
 * 核心跳转：应用鉴权结果 -> {@link AiAuthorizationFilter}。
 */
@Getter
@AllArgsConstructor
public class TrustedRequestContext {

    private final TrustedIdentity identity;
    private final String requestId;
}
