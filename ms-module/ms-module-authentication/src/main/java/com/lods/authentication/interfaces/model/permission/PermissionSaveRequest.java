package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 权限点新增与编辑。权限编码创建后不可修改。
 */
@Data
public class PermissionSaveRequest {

    /** 新增时必填；编辑时忽略（以路径中的权限编码为准） */
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,63}$", message = "权限编码需为大写字母、数字与下划线，且以字母开头")
    private String code;

    @NotBlank(message = "权限名称不能为空")
    private String name;

    /** PAGE 页面可见性 / API 接口能力 */
    private PermissionType type;

    private String module;

    private String action;

    private RiskLevel riskLevel;

    private Boolean requiresApproval;

    /** PAGE 类型必填：与前端路由或页签对应 */
    private String pageKey;

    private Integer sortOrder;

    private String description;
}
