package com.lods.authentication.infrastructure.model.permission;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.permission.PermissionStatus;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import lombok.Data;

import java.time.LocalDateTime;

/** 权限点表持久化行；仅用于 MyBatis 读写。 */
@Data
@TableName("ms_auth_permission")
public class AuthPermissionRow {

    @TableId(type = IdType.ASSIGN_ID)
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

    @TableLogic
    private Integer deleted;
}
