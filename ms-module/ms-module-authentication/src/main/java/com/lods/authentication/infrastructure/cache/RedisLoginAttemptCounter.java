package com.lods.authentication.infrastructure.cache;

import com.lods.authentication.domain.port.LoginAttemptCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RedisLoginAttemptCounter implements LoginAttemptCounter {

    private static final String KEY_PREFIX = "ms:auth:fail:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public int current(String username) {
        String value = redisTemplate.opsForValue().get(KEY_PREFIX + username);
        return value == null ? 0 : Integer.parseInt(value);
    }

    @Override
    public void increase(String username, Duration lockDuration) {
        String key = KEY_PREFIX + username;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, lockDuration);
        }
    }

    @Override
    public void reset(String username) {
        redisTemplate.delete(KEY_PREFIX + username);
    }
}
