package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.domain.model.user.UserPermission;
import com.lods.authentication.domain.port.PermissionCache;
import lombok.RequiredArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * 生效权限聚合：角色继承权限 + 用户级 GRANT − 用户级 DENY，DENY 优先。
 * 缓存键包含 permissionVersion，版本变化后旧键自然失效。
 * 核心跳转：AuthApplicationService/SessionApplicationService -> {@link PermissionGrantDomainService} -> 权限领域服务与缓存。
 */
@Service
@RequiredArgsConstructor
public class PermissionGrantDomainService {

    private static final String CACHE_PREFIX = "ms:auth:perm:";
    private final RolePermissionDomainService rolePermissionService;
    private final UserPermissionDomainService userPermissionService;
    private final PermissionPointDomainService permissionPointService;
    private final PermissionDomainService permissionDomainService;
    private final PermissionCache permissionCache;

    public Set<String> effectivePermissions(EffectivePermissionsQuery query) {
        String cacheKey = query.getUserId() == null
                ? CACHE_PREFIX + "guest:" + query.getRoleCode()
                : CACHE_PREFIX + query.getUserId() + ":" + query.getPermissionVersion();

        String cached = permissionCache.get(cacheKey);
        if (cached != null) {
            return parse(cached);
        }

        List<String> rolePermissions = rolePermissionService.effectiveByRole(query.getRoleCode());
        List<String> grants = new ArrayList<>();
        List<String> denies = new ArrayList<>();

        if (query.getUserId() != null) {
            List<UserPermission> overrides = userPermissionService.listEffectiveByUser(
                    new UserPermissionDomainService.EffectiveQuery(
                            query.getUserId(), LocalDateTime.now(ZoneOffset.UTC)));
            for (UserPermission item : overrides) {
                if (item.getEffect() == GrantEffect.DENY) {
                    denies.add(item.getPermissionCode());
                } else {
                    grants.add(item.getPermissionCode());
                }
            }
        }

        Set<String> merged = permissionDomainService.merge(
                new PermissionDomainService.MergeCommand(rolePermissions, grants, denies));
        permissionCache.put(cacheKey, String.join(",", merged), query.getCacheTtl());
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

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EffectivePermissionsQuery {

        private Long userId;
        private String roleCode;
        private int permissionVersion;
        private Duration cacheTtl;
    }
}
