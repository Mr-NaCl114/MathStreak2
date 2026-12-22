package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import lombok.Data;

@Data
public class PermissionResponse {

    private String code;
    private String name;
    /** PAGE 页面可见性 / API 接口能力 */
    private PermissionType type;
    private String module;
    /** PAGE 类型对应的前端页面标识 */
    private String pageKey;
    private Integer sortOrder;
    private RiskLevel riskLevel;
    private boolean requiresApproval;
    private String description;
}
