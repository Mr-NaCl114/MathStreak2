package com.lods.authentication.infrastructure.model.permission;

import com.lods.authentication.domain.model.permission.PermissionStatus;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import lombok.Data;

import java.time.LocalDateTime;

/** 权限点仓储输入输出记录。 */
@Data
public class AuthPermissionRecord {

    private Long id;
    private String permissionCode;
    private PermissionType permType;
    private String pageKey;
    private Integer sortOrder;
    private String permissionName;
    private String moduleCode;
    private String actionCode;
    private RiskLevel riskLevel;
    private Integer requiresApproval;
    private String description;
    private PermissionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
    private Integer deleted;
}
