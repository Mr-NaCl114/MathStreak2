package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.model.user.UserPermissionLookupCriteria;
import com.lods.authentication.infrastructure.model.user.UserPermissionReplaceCriteria;
import com.lods.authentication.infrastructure.repo.mapper.UserPermissionMapper;
import com.lods.authentication.infrastructure.model.user.UserPermissionRecord;
import com.lods.authentication.infrastructure.model.user.UserPermissionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户级授权仓储适配器。
 * 核心跳转：UserPermissionDomainService -> {@link UserPermissionRepository} -> UserPermissionMapper。
 */
@Repository
@RequiredArgsConstructor
public class UserPermissionRepository {

    private final UserPermissionMapper mapper;
    private final RepoModelAssembler assembler;

    public List<UserPermissionRecord> listByUser(Long userId) {
        return assembler.toUserPermissionRecords(mapper.selectList(
                new LambdaQueryWrapper<UserPermissionRow>()
                        .eq(UserPermissionRow::getUserId, userId)
                        .orderByAsc(UserPermissionRow::getPermissionCode)));
    }

    public List<UserPermissionRecord> listEffectiveByUser(UserPermissionLookupCriteria criteria) {
        return assembler.toUserPermissionRecords(mapper.selectList(
                new LambdaQueryWrapper<UserPermissionRow>()
                        .eq(UserPermissionRow::getUserId, criteria.getUserId())
                        .and(wrapper -> wrapper.isNull(UserPermissionRow::getExpireAt)
                        .or()
                        .gt(UserPermissionRow::getExpireAt, criteria.getNow()))));
    }

    public void replaceAll(UserPermissionReplaceCriteria criteria) {
        mapper.delete(new LambdaQueryWrapper<UserPermissionRow>()
                .eq(UserPermissionRow::getUserId, criteria.getUserId()));
        for (UserPermissionRecord item : criteria.getItems()) {
            mapper.insert(assembler.toRow(item));
        }
    }
}
