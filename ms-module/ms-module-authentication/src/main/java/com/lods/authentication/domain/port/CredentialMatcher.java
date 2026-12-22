package com.lods.authentication.domain.port;

/**
 * 口令匹配端口：认证规则留在 domain，具体哈希算法由 infrastructure 实现。
 */
public interface CredentialMatcher {

    boolean matches(String rawPassword, String encodedPassword);
}
