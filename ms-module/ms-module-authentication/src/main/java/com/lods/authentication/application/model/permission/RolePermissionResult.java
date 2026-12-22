package com.lods.authentication.application.model.permission;

import lombok.Data;

import java.util.List;

/** 角色权限配置结果。 */
@Data
public class RolePermissionResult {

    private String roleCode;
    private List<String> own;
    private List<String> effective;
}
