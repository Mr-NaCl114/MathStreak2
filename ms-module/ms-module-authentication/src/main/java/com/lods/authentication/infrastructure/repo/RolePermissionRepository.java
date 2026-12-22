package com.lods.authentication.infrastructure.repo;

import com.lods.authentication.domain.model.role.RoleStatus;
import com.lods.authentication.infrastructure.model.permission.RolePermissionReplaceCriteria;
import com.lods.authentication.infrastructure.repo.mapper.RolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色授权关系仓储适配器。
 * 核心跳转：RolePermissionDomainService -> {@link RolePermissionRepository} -> RolePermissionMapper。
 */
@Repository
@RequiredArgsConstructor
public class RolePermissionRepository {

    private final RolePermissionMapper mapper;

    public List<String> ownByRole(String roleCode) {
        return mapper.selectOwnByRole(roleCode);
    }

    public List<String> effectiveByRole(String roleCode) {
        return mapper.selectEffectiveByRole(roleCode, RoleStatus.ACTIVE);
    }

    public List<String> rolesByPermissionCodes(List<String> codes) {
        return mapper.selectRolesByPermissionCodes(codes);
    }

    public void replaceOwn(RolePermissionReplaceCriteria criteria) {
        mapper.deleteByRole(criteria.getRoleCode());
        if (!criteria.getPermissionCodes().isEmpty()) {
            mapper.insertBatch(criteria.getRoleCode(), criteria.getPermissionCodes());
        }
    }

    public void deleteByRole(String roleCode) {
        mapper.deleteByRole(roleCode);
    }

    public void bumpPermissionVersionByRole(String roleCode) {
        mapper.bumpPermissionVersionByRole(roleCode);
    }
}
