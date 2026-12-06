package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.AuthPermission;
import com.lods.authentication.domain.model.UserPermission;
import com.lods.authentication.domain.port.PermissionCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * 生效权限聚合：角色继承权限 + 用户级 GRANT − 用户级 DENY，DENY 优先。
 * 缓存键包含 permissionVersion，版本变化后旧键自然失效。
 */
@Service
@RequiredArgsConstructor
public class PermissionGrantDomainService {

    private static final String CACHE_PREFIX = "ms:auth:perm:";
    private static final String DENY = "DENY";

    private final RolePermissionDomainService rolePermissionService;
    private final UserPermissionDomainService userPermissionService;
    private final PermissionPointDomainService permissionPointService;
    private final PermissionDomainService permissionDomainService;
    private final PermissionCache permissionCache;

    public Set<String> effectivePermissions(Long userId, String roleCode, int permissionVersion, Duration cacheTtl) {
        String cacheKey = userId == null
                ? CACHE_PREFIX + "guest:" + roleCode
                : CACHE_PREFIX + userId + ":" + permissionVersion;

        String cached = permissionCache.get(cacheKey);
        if (cached != null) {
            return parse(cached);
        }

        List<String> rolePermissions = rolePermissionService.effectiveByRole(roleCode);
        List<String> grants = new ArrayList<>();
        List<String> denies = new ArrayList<>();

        if (userId != null) {
            List<UserPermission> overrides = userPermissionService.listEffectiveByUser(
                    userId, LocalDateTime.now(ZoneOffset.UTC));
            for (UserPermission item : overrides) {
                if (DENY.equalsIgnoreCase(item.getEffect())) {
                    denies.add(item.getPermissionCode());
                } else {
                    grants.add(item.getPermissionCode());
                }
            }
        }

        Set<String> merged = permissionDomainService.merge(rolePermissions, grants, denies);
        permissionCache.put(cacheKey, String.join(",", merged), cacheTtl);
        return merged;
    }

    /** 生效权限码中属于页面资源的部分，按展示顺序 */
    public List<AuthPermission> visiblePages(Collection<String> effectiveCodes) {
        return permissionPointService.findPagesByCodes(effectiveCodes);
    }

    private Set<String> parse(String raw) {
        if (raw.isBlank()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(Arrays.asList(raw.split(",")));
    }
}
