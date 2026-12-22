package com.lods.util;

/**
 * 认证服务与网关共享的内部鉴权材料，仅供本地测试。
 * 核心跳转：Gateway introspection 客户端 -> Authentication 内部鉴权端点。
 */
public final class InternalAuthMaterial {

    private static final String INTERNAL_AUTH_KEY = "KKxS1DXqJXDDs3kYQGjlVUPIX8LnMjEi";

    private InternalAuthMaterial() {
    }

    public static String internalAuthKey() {
        return INTERNAL_AUTH_KEY;
    }
}
