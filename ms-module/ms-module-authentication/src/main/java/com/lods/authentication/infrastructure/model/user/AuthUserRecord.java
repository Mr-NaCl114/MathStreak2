package com.lods.authentication.infrastructure.model.user;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户仓储输入输出记录。 */
@Data
public class AuthUserRecord {

    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String roleCode;
    private UserStatus status;
    private Integer permissionVersion;
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
    private Integer deleted;
}
