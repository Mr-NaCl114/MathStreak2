package com.lods.authentication.domain.model.user;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthUser {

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
