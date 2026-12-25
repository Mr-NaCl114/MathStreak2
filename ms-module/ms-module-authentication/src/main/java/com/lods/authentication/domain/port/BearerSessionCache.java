package com.lods.authentication.domain.port;

import com.lods.types.auth.BearerSession;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

/**
 * Bearer 会话缓存端口：签发与令牌失效业务只声明会话快照写入与删除能力。
 * 核心跳转：Auth/Token ApplicationService -> {@link BearerSessionCache} -> infrastructure adapter。
 */
public interface BearerSessionCache {

    void put(BearerSession session, Duration ttl);

    void deleteAll(Collection<String> tokenHashes);

    default void delete(String tokenHash) {
        deleteAll(List.of(tokenHash));
    }
}
