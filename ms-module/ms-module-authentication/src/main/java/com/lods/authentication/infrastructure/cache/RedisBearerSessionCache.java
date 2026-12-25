package com.lods.authentication.infrastructure.cache;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.port.BearerSessionCache;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectException;
import com.lods.util.BearerSessionKey;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

/**
 * Bearer 会话 Redis 缓存适配器：写入网关可直接消费的 JSON 快照并同步删除失效键。
 * 核心跳转：BearerSessionCache -> {@link RedisBearerSessionCache} -> StringRedisTemplate/ObjectMapper。
 */
@Component
@RequiredArgsConstructor
public class RedisBearerSessionCache implements BearerSessionCache {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void put(BearerSession session, Duration ttl) {
        if (ObjectUtils.isEmpty(session) || StringUtils.isBlank(session.getTokenHash())) {
            throw new ProjectException(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE);
        }
        try {
            Duration seconds = Duration.ofSeconds(ttl.getSeconds());
            if (seconds.isZero() || seconds.isNegative()) {
                throw new ProjectException(AuthErrorCode.AUTH_SESSION_EXPIRED);
            }
            redisTemplate.opsForValue().set(
                    BearerSessionKey.fromTokenHash(session.getTokenHash()),
                    objectMapper.writeValueAsString(session),
                    seconds);
        } catch (ProjectException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw ProjectException.of(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE, exception);
        }
    }

    @Override
    public void deleteAll(Collection<String> tokenHashes) {
        if (ObjectUtils.isEmpty(tokenHashes)) {
            return;
        }
        List<String> keys = tokenHashes.stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .map(BearerSessionKey::fromTokenHash)
                .toList();
        if (keys.isEmpty()) {
            return;
        }
        try {
            redisTemplate.delete(keys);
        } catch (RuntimeException exception) {
            throw ProjectException.of(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE, exception);
        }
    }
}
