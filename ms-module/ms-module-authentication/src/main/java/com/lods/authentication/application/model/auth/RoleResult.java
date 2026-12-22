package com.lods.authentication.application.model.auth;

import com.lods.authentication.domain.model.role.RoleStatus;
import lombok.Data;

/** 角色管理结果。 */
@Data
public class RoleResult {

    private Long id;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private String description;
    private Integer sortOrder;
    private boolean builtIn;
    private RoleStatus status;
}
