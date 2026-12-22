package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.repo.mapper.AuthRoleMapper;
import com.lods.authentication.infrastructure.model.role.AuthRoleRecord;
import com.lods.authentication.infrastructure.model.role.AuthRoleRow;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色仓储适配器。
 * 核心跳转：RoleDomainService -> {@link RoleRepository} -> AuthRoleMapper。
 */
@Repository
@RequiredArgsConstructor
public class RoleRepository {

    private final AuthRoleMapper mapper;
    private final RepoModelAssembler assembler;

    public List<AuthRoleRecord> listAll() {
        return assembler.toRoleRecords(mapper.selectList(new LambdaQueryWrapper<AuthRoleRow>()
                .orderByDesc(AuthRoleRow::getRoleLevel)
                .orderByAsc(AuthRoleRow::getSortOrder)
                .orderByAsc(AuthRoleRow::getRoleCode)));
    }

    public AuthRoleRecord findByCode(String roleCode) {
        return assembler.toRecord(mapper.selectOne(new LambdaQueryWrapper<AuthRoleRow>()
                .eq(AuthRoleRow::getRoleCode, roleCode)));
    }

    public boolean existsByCode(String roleCode) {
        return mapper.selectCount(new LambdaQueryWrapper<AuthRoleRow>()
                .eq(AuthRoleRow::getRoleCode, roleCode)) > 0;
    }

    public long countAll() {
        return mapper.selectCount(null);
    }

    public AuthRoleRecord create(AuthRoleRecord role) {
        AuthRoleRow row = assembler.toRow(role);
        try {
            mapper.insert(row);
        } catch (DuplicateKeyException exception) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_CODE_EXISTS, role.getRoleCode());
        }
        return assembler.toRecord(row);
    }

    public void update(AuthRoleRecord role) {
        mapper.updateById(assembler.toRow(role));
    }

    public void delete(Long id) {
        mapper.deleteById(id);
    }
}
