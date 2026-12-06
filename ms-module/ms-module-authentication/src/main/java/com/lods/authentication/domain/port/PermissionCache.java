package com.lods.authentication.domain.port;

import java.time.Duration;

/**
 * 权限缓存端口：domain 只声明能力，Redis 实现放在 infrastructure。
 */
public interface PermissionCache {

    String get(String key);

    void put(String key, String value, Duration ttl);
}
