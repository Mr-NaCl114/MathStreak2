package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.model.permission.PermissionStatus;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.model.permission.PageKeyCriteria;
import com.lods.authentication.infrastructure.repo.mapper.AuthPermissionMapper;
import com.lods.authentication.infrastructure.model.permission.AuthPermissionRecord;
import com.lods.authentication.infrastructure.model.permission.AuthPermissionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 权限点仓储适配器。
 * 核心跳转：PermissionPointDomainService -> {@link PermissionRepository} -> AuthPermissionMapper。
 */
@Repository
@RequiredArgsConstructor
public class PermissionRepository {

    private final AuthPermissionMapper mapper;
    private final RepoModelAssembler assembler;

    public List<AuthPermissionRecord> listActive() {
        return assembler.toAuthPermissionRecords(mapper.selectList(
                new LambdaQueryWrapper<AuthPermissionRow>()
                        .eq(AuthPermissionRow::getStatus, PermissionStatus.ACTIVE)
                        .orderByAsc(AuthPermissionRow::getPermType)
                        .orderByAsc(AuthPermissionRow::getModuleCode)
                        .orderByAsc(AuthPermissionRow::getSortOrder)
                        .orderByAsc(AuthPermissionRow::getPermissionCode)));
    }

    public List<AuthPermissionRecord> listPages() {
        return assembler.toAuthPermissionRecords(mapper.selectList(
                new LambdaQueryWrapper<AuthPermissionRow>()
                        .eq(AuthPermissionRow::getPermType, PermissionType.PAGE)
                        .eq(AuthPermissionRow::getStatus, PermissionStatus.ACTIVE)
                        .orderByAsc(AuthPermissionRow::getSortOrder)
                        .orderByAsc(AuthPermissionRow::getPermissionCode)));
    }

    public List<AuthPermissionRecord> findPagesByCodes(Collection<String> codes) {
        return assembler.toAuthPermissionRecords(mapper.selectList(
                new LambdaQueryWrapper<AuthPermissionRow>()
                        .eq(AuthPermissionRow::getPermType, PermissionType.PAGE)
                        .eq(AuthPermissionRow::getStatus, PermissionStatus.ACTIVE)
                        .in(AuthPermissionRow::getPermissionCode, codes)
                        .orderByAsc(AuthPermissionRow::getSortOrder)
                        .orderByAsc(AuthPermissionRow::getPermissionCode)));
    }

    public AuthPermissionRecord findByCode(String code) {
        return assembler.toRecord(mapper.selectOne(new LambdaQueryWrapper<AuthPermissionRow>()
                .eq(AuthPermissionRow::getPermissionCode, code)));
    }

    public boolean existsByCode(String code) {
        return mapper.selectCount(new LambdaQueryWrapper<AuthPermissionRow>()
                .eq(AuthPermissionRow::getPermissionCode, code)) > 0;
    }

    public long countByCodes(List<String> codes) {
        return mapper.selectCount(new LambdaQueryWrapper<AuthPermissionRow>()
                .in(AuthPermissionRow::getPermissionCode, codes));
    }

    public boolean pageKeyTaken(PageKeyCriteria criteria) {
        return mapper.selectCount(new LambdaQueryWrapper<AuthPermissionRow>()
                .eq(AuthPermissionRow::getPermType, PermissionType.PAGE)
                .eq(AuthPermissionRow::getPageKey, criteria.getPageKey())
                .ne(AuthPermissionRow::getPermissionCode, criteria.getExcludeCode())) > 0;
    }

    public AuthPermissionRecord create(AuthPermissionRecord permission) {
        AuthPermissionRow row = assembler.toRow(permission);
        try {
            mapper.insert(row);
        } catch (DuplicateKeyException exception) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_CODE_EXISTS,
                    permission.getPermissionCode());
        }
        return assembler.toRecord(row);
    }

    public void update(AuthPermissionRecord permission) {
        mapper.updateById(assembler.toRow(permission));
    }

    public void delete(Long id) {
        mapper.deleteById(id);
    }
}
