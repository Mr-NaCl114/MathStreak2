package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.model.user.UserPageCriteria;
import com.lods.authentication.infrastructure.model.user.UserRoleCountCriteria;
import com.lods.authentication.infrastructure.repo.mapper.AuthUserMapper;
import com.lods.authentication.infrastructure.repo.mapper.UserQueryMapper;
import com.lods.authentication.infrastructure.model.user.AuthUserRecord;
import com.lods.authentication.infrastructure.model.user.AuthUserRow;
import com.lods.authentication.infrastructure.model.user.UserSummaryRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户主体仓储适配器。
 * 核心跳转：UserDomainService -> {@link UserRepository} -> AuthUserMapper/UserQueryMapper。
 */
@Repository
@RequiredArgsConstructor
public class UserRepository {

    private final AuthUserMapper mapper;
    private final UserQueryMapper queryMapper;
    private final RepoModelAssembler assembler;

    public AuthUserRecord findById(Long id) {
        return assembler.toRecord(mapper.selectById(id));
    }

    public AuthUserRecord findByUsername(String username) {
        return assembler.toRecord(mapper.selectOne(new LambdaQueryWrapper<AuthUserRow>()
                .eq(AuthUserRow::getUsername, username)));
    }

    public long countByRole(UserRoleCountCriteria criteria) {
        LambdaQueryWrapper<AuthUserRow> query = new LambdaQueryWrapper<AuthUserRow>()
                .eq(AuthUserRow::getRoleCode, criteria.getRoleCode());
        if (criteria.getExcludeUserId() != null) {
            query.ne(AuthUserRow::getId, criteria.getExcludeUserId());
        }
        return mapper.selectCount(query);
    }

    public List<String> roleCodesInUse(List<String> roleCodes) {
        return queryMapper.selectRoleCodesInUse(roleCodes);
    }

    public long countUsers(String keyword) {
        return queryMapper.countUsers(keyword);
    }

    public List<UserSummaryRecord> pageUsers(UserPageCriteria criteria) {
        return assembler.toSummaryRecords(queryMapper.selectPage(
                criteria.getKeyword(), criteria.getOffset(), criteria.getLimit()));
    }

    public void update(AuthUserRecord user) {
        mapper.updateById(assembler.toRow(user));
    }
}
