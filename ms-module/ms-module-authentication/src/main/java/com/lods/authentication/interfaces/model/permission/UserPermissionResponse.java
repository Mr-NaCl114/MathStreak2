package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserPermissionResponse {

    private String permissionCode;
    private GrantEffect effect;
    private PermissionScopeType scopeType;
    private String scopeValue;
    private LocalDateTime expireAt;
}
