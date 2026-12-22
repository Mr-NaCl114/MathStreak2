package com.lods.authentication.infrastructure.model.permission;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 覆盖角色自身权限的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RolePermissionReplaceCriteria {

    private String roleCode;
    private List<String> permissionCodes;
}
