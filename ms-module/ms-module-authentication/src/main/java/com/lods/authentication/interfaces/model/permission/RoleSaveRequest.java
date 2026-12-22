package com.lods.authentication.interfaces.model.permission;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 角色新增与编辑。角色编码创建后不可修改。
 */
@Data
public class RoleSaveRequest {

    /** 新增时必填；编辑时忽略（以路径中的角色编码为准） */
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,31}$", message = "角色编码需为大写字母、数字与下划线，且以字母开头")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    /** 自建角色必填；内置角色忽略 */
    @Min(value = 1, message = "角色等级最小为 1")
    @Max(value = 999, message = "角色等级最大为 999")
    private Integer roleLevel;

    private String description;

    private Integer sortOrder;
}
