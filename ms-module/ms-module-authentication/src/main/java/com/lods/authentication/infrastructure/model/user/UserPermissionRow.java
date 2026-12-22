package com.lods.authentication.infrastructure.model.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户权限表持久化行；仅用于 MyBatis 读写。 */
@Data
@TableName("ms_auth_user_permission")
public class UserPermissionRow {

    @TableId(type = IdType.ASSIGN_ID)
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
