package com.lods.authentication.infrastructure.model.user;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户权限仓储输入输出记录。 */
@Data
public class UserPermissionRecord {

    private Long id;
    private Long userId;
    private String permissionCode;
    private GrantEffect effect;
    private PermissionScopeType scopeType;
    private String scopeValue;
    private Long grantedBy;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
}
