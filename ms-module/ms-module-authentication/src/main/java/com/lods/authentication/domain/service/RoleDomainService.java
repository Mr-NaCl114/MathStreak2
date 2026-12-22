package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.infrastructure.repo.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色：本模块业务与角色表操作。
 * 核心跳转：AuthApplicationService/PermissionAdminService -> {@link RoleDomainService} -> {@link RoleRepository}。
 */
@Service
@RequiredArgsConstructor
public class RoleDomainService {

    private final RoleRepository roleRepository;
    private final RepoAssembler repoAssembler;

    public List<AuthRole> listAll() {
        return repoAssembler.toRoles(roleRepository.listAll());
    }

    public AuthRole findByCode(String roleCode) {
        return repoAssembler.toModel(roleRepository.findByCode(roleCode));
    }

    public AuthRole requireByCode(String roleCode) {
        AuthRole role = findByCode(roleCode);
        if (role == null) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_NOT_FOUND, roleCode);
        }
        return role;
    }

    public boolean existsByCode(String roleCode) {
        return roleRepository.existsByCode(roleCode);
    }

    public long countAll() {
        return roleRepository.countAll();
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
        return repoAssembler.toModel(roleRepository.create(repoAssembler.toRecord(role)));
    }

    public void update(AuthRole role) {
        roleRepository.update(repoAssembler.toRecord(role));
    }

    public void delete(Long id) {
        roleRepository.delete(id);
    }
}
