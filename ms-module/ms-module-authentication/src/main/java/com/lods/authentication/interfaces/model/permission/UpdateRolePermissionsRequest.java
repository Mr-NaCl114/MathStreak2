package com.lods.authentication.interfaces.model.permission;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UpdateRolePermissionsRequest {

    @NotNull(message = "权限列表不能为空")
    private List<String> permissionCodes;
}
