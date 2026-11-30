package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ms_auth_user_permission")
public class UserPermission {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;
    private String permissionCode;
    private String effect;
    private String scopeType;
    private String scopeValue;
    private Long grantedBy;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
}
