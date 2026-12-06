package com.lods.authentication.domain.service;

import com.lods.authentication.infrastructure.repo.RolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色授权关系：只存角色自身权限，继承在查询时按内置角色等级聚合。
 */
@Service
@RequiredArgsConstructor
public class RolePermissionDomainService {

    private final RolePermissionMapper rolePermissionMapper;

    /** 角色自身配置的权限 */
    public List<String> ownByRole(String roleCode) {
        return rolePermissionMapper.selectOwnByRole(roleCode);
    }

    /** 含继承的生效权限：内置角色按等级继承，自建角色只有自身 */
    public List<String> effectiveByRole(String roleCode) {
        return rolePermissionMapper.selectEffectiveByRole(roleCode);
    }

    /** 引用了指定权限点的角色 */
    public List<String> rolesByPermissionCodes(List<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        return rolePermissionMapper.selectRolesByPermissionCodes(codes);
    }

    /** 覆盖式替换角色自身权限 */
    public void replaceOwn(String roleCode, List<String> permissionCodes) {
        rolePermissionMapper.deleteByRole(roleCode);
        if (!permissionCodes.isEmpty()) {
            rolePermissionMapper.insertBatch(roleCode, permissionCodes);
        }
    }

    public void deleteByRole(String roleCode) {
        rolePermissionMapper.deleteByRole(roleCode);
    }

    /** 让该角色下所有用户的旧令牌失效 */
    public void bumpPermissionVersionByRole(String roleCode) {
        rolePermissionMapper.bumpPermissionVersionByRole(roleCode);
    }
}
