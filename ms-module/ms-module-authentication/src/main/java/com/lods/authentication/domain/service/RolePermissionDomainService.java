package com.lods.authentication.domain.service;

import com.lods.authentication.infrastructure.model.permission.RolePermissionReplaceCriteria;
import com.lods.authentication.infrastructure.repo.RolePermissionRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色授权关系：只存角色自身权限，继承在查询时按内置角色等级聚合。
 * 核心跳转：PermissionGrantDomainService/PermissionAdminService -> {@link RolePermissionDomainService} -> {@link RolePermissionRepository}。
 */
@Service
@RequiredArgsConstructor
public class RolePermissionDomainService {

    private final RolePermissionRepository rolePermissionRepository;

    /** 角色自身配置的权限 */
    public List<String> ownByRole(String roleCode) {
        return rolePermissionRepository.ownByRole(roleCode);
    }

    /** 含继承的生效权限：内置角色按等级继承，自建角色只有自身 */
    public List<String> effectiveByRole(String roleCode) {
        return rolePermissionRepository.effectiveByRole(roleCode);
    }

    /** 引用了指定权限点的角色 */
    public List<String> rolesByPermissionCodes(List<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        return rolePermissionRepository.rolesByPermissionCodes(codes);
    }

    /** 覆盖式替换角色自身权限 */
    public void replaceOwn(ReplaceCommand command) {
        rolePermissionRepository.replaceOwn(
                new RolePermissionReplaceCriteria(command.getRoleCode(),
                        command.getPermissionCodes()));
    }

    public void deleteByRole(String roleCode) {
        rolePermissionRepository.deleteByRole(roleCode);
    }

    /** 让该角色下所有用户的旧令牌失效 */
    public void bumpPermissionVersionByRole(String roleCode) {
        rolePermissionRepository.bumpPermissionVersionByRole(roleCode);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReplaceCommand {

        private String roleCode;
        private List<String> permissionCodes;
    }
}
