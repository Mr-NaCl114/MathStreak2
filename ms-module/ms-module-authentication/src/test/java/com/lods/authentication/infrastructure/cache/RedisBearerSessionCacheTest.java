package com.lods.authentication.infrastructure.cache;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectException;
import com.lods.util.BearerSessionKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisBearerSessionCacheTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final JsonMapper objectMapper = new JsonMapper();
    private RedisBearerSessionCache cache;

    @BeforeEach
    void setUp() {
        cache = new RedisBearerSessionCache(redisTemplate, objectMapper);
    }

    @Test
    void writesBearerSessionJsonWithTokenHashKeyAndSecondsTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        BearerSession session = new BearerSession(18L, "USER", "SYSTEM_ADMIN", 3,
                "jti-18", "管理员", Set.of("USER_VIEW"), 1_900_000_000L,
                "a".repeat(64));

        cache.put(session, Duration.ofSeconds(90));

        ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(
                org.mockito.ArgumentMatchers.eq(BearerSessionKey.fromTokenHash("a".repeat(64))),
                valueCaptor.capture(),
                org.mockito.ArgumentMatchers.eq(Duration.ofSeconds(90)));
        BearerSession stored = objectMapper.readValue(valueCaptor.getValue(), BearerSession.class);
        assertThat(stored).isEqualTo(session);
        assertThat(stored.getTokenHash()).isEqualTo("a".repeat(64));
    }

    @Test
    void deletesDistinctBearerKeysByTokenHash() {
        cache.deleteAll(List.of("hash-a", "hash-b", "hash-a", " "));

        verify(redisTemplate).delete(List.of(
                BearerSessionKey.fromTokenHash("hash-a"),
                BearerSessionKey.fromTokenHash("hash-b")));
    }

    @Test
    void convertsRedisFailureToUnifiedProjectException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        BearerSession session = new BearerSession(18L, "USER", "SYSTEM_ADMIN", 3,
                "jti-18", "管理员", Set.of(), 1_900_000_000L, "hash-a");
        doThrow(new IllegalStateException("redis down"))
                .when(valueOperations).set(anyString(), anyString(), any(Duration.class));

        assertThatThrownBy(() -> cache.put(session, Duration.ofSeconds(30)))
                .isInstanceOfSatisfying(ProjectException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE));
    }
}
