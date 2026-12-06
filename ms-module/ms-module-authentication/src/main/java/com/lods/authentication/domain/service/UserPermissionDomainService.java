package com.lods.authentication.domain.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.model.UserPermission;
import com.lods.authentication.infrastructure.repo.UserPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户级附加授权（GRANT / DENY）：本模块业务与用户权限表操作。
 */
@Service
@RequiredArgsConstructor
public class UserPermissionDomainService {

    private final UserPermissionMapper userPermissionMapper;

    public List<UserPermission> listByUser(Long userId) {
        return userPermissionMapper.selectList(new LambdaQueryWrapper<UserPermission>()
                .eq(UserPermission::getUserId, userId)
                .orderByAsc(UserPermission::getPermissionCode));
    }

    /** 未过期的用户级授权 */
    public List<UserPermission> listEffectiveByUser(Long userId, LocalDateTime now) {
        return userPermissionMapper.selectList(new LambdaQueryWrapper<UserPermission>()
                .eq(UserPermission::getUserId, userId)
                .and(w -> w.isNull(UserPermission::getExpireAt)
                        .or()
                        .gt(UserPermission::getExpireAt, now)));
    }

    /** 覆盖式替换用户级授权 */
    public void replaceAll(Long userId, List<UserPermission> items) {
        userPermissionMapper.delete(new LambdaQueryWrapper<UserPermission>()
                .eq(UserPermission::getUserId, userId));
        for (UserPermission item : items) {
            userPermissionMapper.insert(item);
        }
    }
}
