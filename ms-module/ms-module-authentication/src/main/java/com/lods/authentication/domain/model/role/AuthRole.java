package com.lods.authentication.domain.model.role;

import com.lods.authentication.domain.model.role.RoleStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthRole {

    private Long id;

    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private String parentRoleCode;
    private Integer builtIn;
    private String description;
    private Integer sortOrder;
    private RoleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;

    private Integer deleted;
}
