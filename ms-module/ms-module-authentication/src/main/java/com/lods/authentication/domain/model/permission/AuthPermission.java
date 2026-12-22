package com.lods.authentication.domain.model.permission;

import com.lods.authentication.domain.model.permission.PermissionStatus;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuthPermission {

    private Long id;

    private String permissionCode;
    /** PAGE 页面可见性 / API 接口能力 */
    private PermissionType permType;
    /** PAGE 类型对应的前端页面标识（路由或页签） */
    private String pageKey;
    /** PAGE 类型的展示顺序 */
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
