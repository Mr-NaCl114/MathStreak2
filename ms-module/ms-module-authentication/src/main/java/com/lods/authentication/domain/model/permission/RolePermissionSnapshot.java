package com.lods.authentication.domain.model.permission;

import lombok.Data;

import java.util.List;

/** 角色自身权限与继承后生效权限快照。 */
@Data
public class RolePermissionSnapshot {

    private String roleCode;
    private List<String> own;
    private List<String> effective;
}
