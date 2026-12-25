package com.lods.util;

/**
 * Bearer 会话 Redis 键的统一构造入口。
 * 核心跳转：令牌原文/摘要 -> {@link BearerSessionKey} -> Redis 会话键。
 */
public final class BearerSessionKey {

    public static final String PREFIX = "ms:auth:bearer:";

    private BearerSessionKey() {
    }

    public static String fromToken(String token) {
        return PREFIX + DigestUtil.sha256Hex(token);
    }

    public static String fromTokenHash(String tokenHash) {
        return PREFIX + tokenHash;
    }
}
