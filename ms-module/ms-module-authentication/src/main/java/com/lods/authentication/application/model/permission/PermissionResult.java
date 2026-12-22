package com.lods.authentication.application.model.permission;

import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import lombok.Data;

/** 权限点管理结果。 */
@Data
public class PermissionResult {

    private String code;
    private String name;
    private PermissionType type;
    private String module;
    private String pageKey;
    private Integer sortOrder;
    private RiskLevel riskLevel;
    private boolean requiresApproval;
    private String description;
}
