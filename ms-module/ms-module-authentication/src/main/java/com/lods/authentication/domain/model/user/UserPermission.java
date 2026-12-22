package com.lods.authentication.domain.model.user;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserPermission {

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
