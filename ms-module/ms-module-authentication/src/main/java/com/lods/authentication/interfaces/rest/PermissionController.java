package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.PermissionAdminService;
import com.lods.authentication.infrastructure.security.RequirePermission;
import com.lods.authentication.interfaces.dto.PermissionResponse;
import com.lods.authentication.interfaces.dto.RolePermissionResponse;
import com.lods.authentication.interfaces.dto.RoleResponse;
import com.lods.authentication.interfaces.dto.UpdateRolePermissionsRequest;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class PermissionController {

    private final PermissionAdminService adminService;

    public PermissionController(PermissionAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/roles")
    @RequirePermission({"PERMISSION_MANAGE", "USER_VIEW", "ROLE_ASSIGN"})
    public DataResponse<List<RoleResponse>> roles() {
        return DataResponse.success(adminService.listRoles());
    }

    @GetMapping("/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<PermissionResponse>> permissions() {
        return DataResponse.success(adminService.listPermissions());
    }

    @GetMapping("/roles/{roleCode}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<RolePermissionResponse> rolePermissions(@PathVariable String roleCode) {
        return DataResponse.success(adminService.getRolePermissions(roleCode));
    }

    @PutMapping("/roles/{roleCode}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public BaseResponse updateRolePermissions(@PathVariable String roleCode,
                                              @Valid @RequestBody UpdateRolePermissionsRequest request) {
        adminService.updateRolePermissions(roleCode, request.getPermissionCodes());
        return BaseResponse.success();
    }
}
