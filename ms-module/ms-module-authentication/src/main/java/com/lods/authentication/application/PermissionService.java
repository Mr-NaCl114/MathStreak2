package com.lods.authentication.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.model.UserPermission;
import com.lods.authentication.domain.service.PermissionDomainService;
import com.lods.authentication.repo.RolePermissionMapper;
import com.lods.authentication.repo.UserPermissionMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * 权限聚合与缓存。缓存键包含 permissionVersion，版本变化后旧键自然失效。
 */
@Service
public class PermissionService {

    private static final String CACHE_PREFIX = "ms:auth:perm:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final RolePermissionMapper rolePermissionMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final PermissionDomainService domainService;
    private final StringRedisTemplate redisTemplate;

    public PermissionService(RolePermissionMapper rolePermissionMapper,
                             UserPermissionMapper userPermissionMapper,
                             PermissionDomainService domainService,
                             StringRedisTemplate redisTemplate) {
        this.rolePermissionMapper = rolePermissionMapper;
        this.userPermissionMapper = userPermissionMapper;
        this.domainService = domainService;
        this.redisTemplate = redisTemplate;
    }

    public Set<String> effectivePermissions(Long userId, String roleCode, int permissionVersion) {
        String cacheKey = userId == null
                ? CACHE_PREFIX + "guest:" + roleCode
                : CACHE_PREFIX + userId + ":" + permissionVersion;

        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return parse(cached);
        }

        List<String> rolePermissions = rolePermissionMapper.selectEffectiveByRole(roleCode);
        List<String> grants = new ArrayList<>();
        List<String> denies = new ArrayList<>();

        if (userId != null) {
            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
            List<UserPermission> overrides = userPermissionMapper.selectList(
                    new LambdaQueryWrapper<UserPermission>()
                            .eq(UserPermission::getUserId, userId)
                            .and(w -> w.isNull(UserPermission::getExpireAt)
                                    .or()
                                    .gt(UserPermission::getExpireAt, now)));
            for (UserPermission item : overrides) {
                if ("DENY".equalsIgnoreCase(item.getEffect())) {
                    denies.add(item.getPermissionCode());
                } else {
                    grants.add(item.getPermissionCode());
                }
            }
        }

        Set<String> merged = domainService.merge(rolePermissions, grants, denies);
        redisTemplate.opsForValue().set(cacheKey, String.join(",", merged), CACHE_TTL);
        return merged;
    }

    private Set<String> parse(String raw) {
        if (raw.isBlank()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(Arrays.asList(raw.split(",")));
    }
}
