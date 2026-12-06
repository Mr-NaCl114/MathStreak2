package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.AuthApplicationService;
import com.lods.authentication.application.PermissionAdminService;
import com.lods.authentication.infrastructure.security.AuthContext;
import com.lods.authentication.infrastructure.security.RequirePermission;
import com.lods.authentication.interfaces.dto.*;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthApplicationService authService;
    private final PermissionAdminService adminService;

    @GetMapping("/me")
    public DataResponse<MeResponse> me() {
        return DataResponse.success(authService.me(AuthContext.get()));
    }

    /** 当前身份可见的页面：后端只给可见性，前端据此决定菜单与页签 */
    @GetMapping("/me/pages")
    public DataResponse<List<PageResponse>> myPages() {
        return DataResponse.success(authService.pages(AuthContext.get()));
    }

    @GetMapping
    @RequirePermission("USER_VIEW")
    public DataResponse<UserPageResponse> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return DataResponse.success(adminService.listUsers(keyword, pageNo, pageSize));
    }

    @PutMapping("/{id}/role")
    @RequirePermission("ROLE_ASSIGN")
    public BaseResponse assignRole(@PathVariable Long id,
                                   @Valid @RequestBody AssignRoleRequest request) {
        adminService.assignRole(id, request);
        return BaseResponse.success();
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public DataResponse<List<UserPermissionResponse>> permissions(@PathVariable Long id) {
        return DataResponse.success(adminService.getUserPermissions(id));
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission("PERMISSION_MANAGE")
    public BaseResponse updatePermissions(@PathVariable Long id,
                                          @Valid @RequestBody UpdateUserPermissionsRequest request) {
        adminService.updateUserPermissions(id, request);
        return BaseResponse.success();
    }
}
