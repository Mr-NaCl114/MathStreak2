package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.PermissionAdminService;
import com.lods.authentication.infrastructure.security.RequirePermission;
import com.lods.authentication.interfaces.dto.*;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionAdminService adminService;

    // ---------------------------------------------------------------------
    // 角色
    // ---------------------------------------------------------------------

    @GetMapping("/roles")
    @RequirePermission({"PERMISSION_MANAGE", "USER_VIEW", "ROLE_ASSIGN"})
    public DataResponse<List<RoleResponse>> roles() {
        return DataResponse.success(adminService.listRoles());
    }

    @PostMapping("/roles")
    @RequirePermission("ROLE_CREATE")
    public DataResponse<RoleResponse> createRole(@Valid @RequestBody RoleSaveRequest request) {
        return DataResponse.success(adminService.createRole(request));
    }

    @PutMapping("/roles/{roleCode}")
    @RequirePermission("ROLE_UPDATE")
    public DataResponse<RoleResponse> updateRole(@PathVariable String roleCode,
                                                 @Valid @RequestBody RoleSaveRequest request) {
        return DataResponse.success(adminService.updateRole(roleCode, request));
    }

    /** 批量删除，整批校验：内置角色或仍有用户的角色会整批拒绝 */
    @DeleteMapping("/roles")
    @RequirePermission("ROLE_DELETE")
    public BaseResponse deleteRoles(@Valid @RequestBody BatchCodesRequest request) {
        adminService.deleteRoles(request.getCodes());
        return BaseResponse.success();
    }

    // ---------------------------------------------------------------------
    // 角色授权（页面 + API）
    // ---------------------------------------------------------------------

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

    // ---------------------------------------------------------------------
    // 权限点（页面资源 + API 能力）
    // ---------------------------------------------------------------------

    @GetMapping("/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<PermissionResponse>> permissions() {
        return DataResponse.success(adminService.listPermissions());
    }

    @GetMapping("/pages")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<PageResponse>> pages() {
        return DataResponse.success(adminService.listPages());
    }

    @PostMapping("/permissions")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public DataResponse<PermissionResponse> createPermission(@Valid @RequestBody PermissionSaveRequest request) {
        return DataResponse.success(adminService.createPermission(request));
    }

    @PutMapping("/permissions/{code}")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public DataResponse<PermissionResponse> updatePermission(@PathVariable String code,
                                                             @Valid @RequestBody PermissionSaveRequest request) {
        return DataResponse.success(adminService.updatePermission(code, request));
    }

    /** 批量删除，整批校验：仍被角色授权的权限点会整批拒绝 */
    @DeleteMapping("/permissions")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public BaseResponse deletePermissions(@Valid @RequestBody BatchCodesRequest request) {
        adminService.deletePermissions(request.getCodes());
        return BaseResponse.success();
    }
}
