package com.lods.authentication.domain.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthUser;
import com.lods.authentication.domain.model.UserSummaryRow;
import com.lods.authentication.infrastructure.repo.AuthUserMapper;
import com.lods.authentication.infrastructure.repo.UserQueryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户主体：本模块业务与用户表操作。
 */
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final AuthUserMapper userMapper;
    private final UserQueryMapper userQueryMapper;

    public AuthUser findById(Long id) {
        return userMapper.selectById(id);
    }

    public AuthUser requireById(Long id) {
        AuthUser user = findById(id);
        if (user == null) {
            throw BizException.badRequest("用户不存在");
        }
        return user;
    }

    public AuthUser findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<AuthUser>()
                .eq(AuthUser::getUsername, username));
    }

    /** 指定角色下的用户数，可排除某个用户 */
    public long countByRole(String roleCode, Long excludeUserId) {
        LambdaQueryWrapper<AuthUser> query = new LambdaQueryWrapper<AuthUser>()
                .eq(AuthUser::getRoleCode, roleCode);
        if (excludeUserId != null) {
            query.ne(AuthUser::getId, excludeUserId);
        }
        return userMapper.selectCount(query);
    }

    /** 指定角色中仍有用户的角色编码 */
    public List<String> roleCodesInUse(List<String> roleCodes) {
        if (roleCodes.isEmpty()) {
            return List.of();
        }
        return userQueryMapper.selectRoleCodesInUse(roleCodes);
    }

    public long countUsers(String keyword) {
        return userQueryMapper.countUsers(keyword);
    }

    public List<UserSummaryRow> pageUsers(String keyword, int offset, int limit) {
        return userQueryMapper.selectPage(keyword, offset, limit);
    }

    public void update(AuthUser user) {
        userMapper.updateById(user);
    }
}
