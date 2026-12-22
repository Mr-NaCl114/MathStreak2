package com.lods.authentication.application.model.permission;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户级授权结果。 */
@Data
public class UserPermissionResult {

    private String permissionCode;
    private GrantEffect effect;
    private PermissionScopeType scopeType;
    private String scopeValue;
    private LocalDateTime expireAt;
}
