package com.lods.gateway.infrastructure.client;

import com.lods.gateway.error.GatewayErrorCode;
import com.lods.types.error.ProjectException;

/**
 * 认证内省调用失败。
 * 核心跳转：{@link AuthIntrospectionClient} -> {@link GatewayErrorCode}。
 */
public final class AuthIntrospectionException extends ProjectException {

    public AuthIntrospectionException(GatewayErrorCode errorCode) {
        super(errorCode);
    }

    public AuthIntrospectionException(GatewayErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
