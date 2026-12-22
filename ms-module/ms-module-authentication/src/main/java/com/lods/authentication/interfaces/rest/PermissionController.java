package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.permission.PermissionAdminService;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.permission.BatchCodesRequest;
import com.lods.authentication.interfaces.model.permission.PermissionInputs;
import com.lods.authentication.interfaces.model.auth.PageResponse;
import com.lods.authentication.interfaces.model.permission.PermissionResponse;
import com.lods.authentication.interfaces.model.permission.PermissionSaveRequest;
import com.lods.authentication.interfaces.model.permission.RolePermissionResponse;
import com.lods.authentication.interfaces.model.permission.RoleResponse;
import com.lods.authentication.interfaces.model.permission.RoleSaveRequest;
import com.lods.authentication.interfaces.model.permission.UpdateRolePermissionsRequest;
import com.lods.authentication.interfaces.security.RequirePermission;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色与权限管理 HTTP 适配器：参数解析后立即组装接口值对象并调用 application。
 * 核心跳转：HTTP -> {@link PermissionController} -> PermissionAdminService。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionAdminService adminService;
    private final InterfaceAssembler assembler;

    @GetMapping("/roles")
    @RequirePermission({"PERMISSION_MANAGE", "USER_VIEW", "ROLE_ASSIGN"})
    public DataResponse<List<RoleResponse>> roles() {
        return DataResponse.success(assembler.toRoleResponses(adminService.listRoles()));
    }

    @PostMapping("/roles")
    @RequirePermission("ROLE_CREATE")
    public DataResponse<RoleResponse> createRole(@Valid @RequestBody RoleSaveRequest request) {
        return DataResponse.success(assembler.toResponse(adminService.createRole(
                assembler.toCommand(PermissionInputs.RoleCreate.from(
                        request, WebAuthContext.get())))));
    }

    @PutMapping("/roles/{roleCode}")
    @RequirePermission("ROLE_UPDATE")
    public DataResponse<RoleResponse> updateRole(@PathVariable String roleCode,
                                                 @Valid @RequestBody RoleSaveRequest request) {
        return DataResponse.success(assembler.toResponse(adminService.updateRole(
                assembler.toCommand(PermissionInputs.RoleUpdate.from(
                        roleCode, request, WebAuthContext.get())))));
    }

    @DeleteMapping("/roles")
    @RequirePermission("ROLE_DELETE")
    public BaseResponse deleteRoles(@Valid @RequestBody BatchCodesRequest request) {
        adminService.deleteRoles(assembler.toDeleteRolesCommand(
                PermissionInputs.CodeBatch.from(request, WebAuthContext.get())));
        return BaseResponse.success();
    }

    @GetMapping("/roles/{roleCode}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<RolePermissionResponse> rolePermissions(
            @PathVariable String roleCode) {
        return DataResponse.success(assembler.toResponse(
                adminService.getRolePermissions(roleCode)));
    }

    @PutMapping("/roles/{roleCode}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public BaseResponse updateRolePermissions(
            @PathVariable String roleCode,
            @Valid @RequestBody UpdateRolePermissionsRequest request) {
        adminService.updateRolePermissions(assembler.toCommand(
                PermissionInputs.RolePermissionUpdate.from(
                        roleCode, request, WebAuthContext.get())));
        return BaseResponse.success();
    }

    @GetMapping("/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<PermissionResponse>> permissions() {
        return DataResponse.success(
                assembler.toPermissionResponses(adminService.listPermissions()));
    }

    @GetMapping("/pages")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<PageResponse>> pages() {
        return DataResponse.success(assembler.toPageResponses(adminService.listPages()));
    }

    @PostMapping("/permissions")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public DataResponse<PermissionResponse> createPermission(
            @Valid @RequestBody PermissionSaveRequest request) {
        return DataResponse.success(assembler.toResponse(adminService.createPermission(
                assembler.toCommand(PermissionInputs.PermissionCreate.from(
                        request, WebAuthContext.get())))));
    }

    @PutMapping("/permissions/{code}")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public DataResponse<PermissionResponse> updatePermission(
            @PathVariable String code,
            @Valid @RequestBody PermissionSaveRequest request) {
        return DataResponse.success(assembler.toResponse(adminService.updatePermission(
                assembler.toCommand(PermissionInputs.PermissionUpdate.from(
                        code, request, WebAuthContext.get())))));
    }

    @DeleteMapping("/permissions")
    @RequirePermission("PERMISSION_POINT_MANAGE")
    public BaseResponse deletePermissions(@Valid @RequestBody BatchCodesRequest request) {
        adminService.deletePermissions(assembler.toDeletePermissionsCommand(
                PermissionInputs.CodeBatch.from(request, WebAuthContext.get())));
        return BaseResponse.success();
    }
}
