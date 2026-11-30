package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ms_auth_user")
public class AuthUser {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String username;
    private String passwordHash;
    private String nickname;
    private String roleCode;
    private String status;
    private Integer permissionVersion;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;

    @TableLogic
    private Integer deleted;
}
