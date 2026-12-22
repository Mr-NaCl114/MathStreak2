package com.lods.authentication.infrastructure.security;

import com.lods.util.DigestUtil;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * 生成 32 字节不透明令牌并计算 SHA-256 存储摘要。
 * 核心跳转：AuthApplicationService -> {@link OpaqueTokenProvider} -> SessionApplicationService。
 */
@Component
public class OpaqueTokenProvider {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    public String issue() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String token) {
        return DigestUtil.sha256Hex(token);
    }
}
