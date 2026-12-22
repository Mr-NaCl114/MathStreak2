package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.service.permission.PermissionAdminService;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.permission.AssignRoleRequest;
import com.lods.authentication.interfaces.model.auth.AuthInputs;
import com.lods.authentication.interfaces.model.permission.PermissionInputs;
import com.lods.authentication.interfaces.model.auth.MeResponse;
import com.lods.authentication.interfaces.model.auth.PageResponse;
import com.lods.authentication.interfaces.model.permission.UpdateUserPermissionsRequest;
import com.lods.authentication.interfaces.model.permission.UserPageResponse;
import com.lods.authentication.interfaces.model.permission.UserPermissionResponse;
import com.lods.authentication.interfaces.security.RequirePermission;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前用户与人员管理 HTTP 适配器：仅做参数组装、application 调用与响应转换。
 * 核心跳转：HTTP -> {@link UserController} -> Auth/PermissionAdmin ApplicationService。
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthApplicationService authService;
    private final PermissionAdminService adminService;
    private final InterfaceAssembler assembler;

    @GetMapping("/me")
    public DataResponse<MeResponse> me() {
        return DataResponse.success(assembler.toResponse(authService.me(
                assembler.toMeQuery(new AuthInputs.Authenticated(WebAuthContext.get())))));
    }

    @GetMapping("/me/pages")
    public DataResponse<List<PageResponse>> myPages() {
        return DataResponse.success(assembler.toPageResponses(authService.pages(
                assembler.toPagesQuery(new AuthInputs.Authenticated(
                        WebAuthContext.get())))));
    }

    @GetMapping
    @RequirePermission("USER_VIEW")
    public DataResponse<UserPageResponse> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return DataResponse.success(assembler.toResponse(adminService.listUsers(
                assembler.toCommand(new PermissionInputs.UserList(keyword, pageNo, pageSize)))));
    }

    @PutMapping("/{id}/role")
    @RequirePermission("ROLE_ASSIGN")
    public BaseResponse assignRole(@PathVariable Long id,
                                   @Valid @RequestBody AssignRoleRequest request) {
        adminService.assignRole(assembler.toCommand(PermissionInputs.AssignRole.from(
                id, request, WebAuthContext.get())));
        return BaseResponse.success();
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<UserPermissionResponse>> permissions(@PathVariable Long id) {
        return DataResponse.success(assembler.toUserPermissionResponses(
                adminService.getUserPermissions(id)));
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public BaseResponse updatePermissions(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserPermissionsRequest request) {
        adminService.updateUserPermissions(assembler.toCommand(
                PermissionInputs.UserPermissionUpdate.from(
                        id, request, WebAuthContext.get())));
        return BaseResponse.success();
    }
}
