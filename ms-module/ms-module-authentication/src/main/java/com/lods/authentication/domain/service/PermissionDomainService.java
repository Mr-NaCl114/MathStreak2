package com.lods.authentication.domain.service;

import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 权限聚合规则：角色继承并集 + 用户级 GRANT − 用户级 DENY，DENY 优先。
 */
@Service
public class PermissionDomainService {

    public Set<String> merge(Collection<String> rolePermissions,
                             Collection<String> grants,
                             Collection<String> denies) {
        Set<String> result = new LinkedHashSet<>(rolePermissions);
        result.addAll(grants);
        result.removeAll(denies);
        return result;
    }

    /** 上级角色继承下级全部权限，等级高者覆盖 */
    public boolean atLeast(int ownLevel, int requiredLevel) {
        return ownLevel >= requiredLevel;
    }
}
