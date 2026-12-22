package com.lods.authentication.domain.service;

import org.springframework.stereotype.Service;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 权限聚合规则：角色继承并集 + 用户级 GRANT − 用户级 DENY，DENY 优先。
 * 核心跳转：PermissionGrantDomainService -> {@link PermissionDomainService} -> 生效权限集合。
 */
@Service
public class PermissionDomainService {

    public Set<String> merge(MergeCommand command) {
        Set<String> result = new LinkedHashSet<>(command.getRolePermissions());
        result.addAll(command.getGrants());
        result.removeAll(command.getDenies());
        return result;
    }

    /** 上级角色继承下级全部权限，等级高者覆盖 */
    public boolean atLeast(LevelCheck command) {
        return command.getOwnLevel() >= command.getRequiredLevel();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MergeCommand {

        private Collection<String> rolePermissions;
        private Collection<String> grants;
        private Collection<String> denies;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LevelCheck {

        private int ownLevel;
        private int requiredLevel;
    }
}
