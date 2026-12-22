package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.role.RoleStatus;
import lombok.Data;

@Data
public class RoleResponse {

    private Long id;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private String description;
    private Integer sortOrder;
    /** 是否内置角色：内置角色不可删除，编码与等级不可改 */
    private boolean builtIn;
    private RoleStatus status;
}
