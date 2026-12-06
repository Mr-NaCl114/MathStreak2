package com.lods.authentication.domain.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthRole;
import com.lods.authentication.infrastructure.repo.AuthRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色：本模块业务与角色表操作。
 */
@Service
@RequiredArgsConstructor
public class RoleDomainService {

    private final AuthRoleMapper roleMapper;

    public List<AuthRole> listAll() {
        return roleMapper.selectList(new LambdaQueryWrapper<AuthRole>()
                .orderByDesc(AuthRole::getRoleLevel)
                .orderByAsc(AuthRole::getSortOrder)
                .orderByAsc(AuthRole::getRoleCode));
    }

    public AuthRole findByCode(String roleCode) {
        return roleMapper.selectOne(new LambdaQueryWrapper<AuthRole>()
                .eq(AuthRole::getRoleCode, roleCode));
    }

    public AuthRole requireByCode(String roleCode) {
        AuthRole role = findByCode(roleCode);
        if (role == null) {
            throw BizException.badRequest("角色不存在: " + roleCode);
        }
        return role;
    }

    public boolean existsByCode(String roleCode) {
        return roleMapper.selectCount(new LambdaQueryWrapper<AuthRole>()
                .eq(AuthRole::getRoleCode, roleCode)) > 0;
    }

    public long countAll() {
        return roleMapper.selectCount(null);
    }

    /** 角色等级，角色不存在时返回 0 */
    public int levelOf(String roleCode) {
        AuthRole role = findByCode(roleCode);
        return role == null ? 0 : role.getRoleLevel();
    }

    public boolean isBuiltIn(AuthRole role) {
        return role.getBuiltIn() != null && role.getBuiltIn() == 1;
    }

    public AuthRole create(AuthRole role) {
        roleMapper.insert(role);
        return role;
    }

    public void update(AuthRole role) {
        roleMapper.updateById(role);
    }

    public void delete(Long id) {
        roleMapper.deleteById(id);
    }
}
