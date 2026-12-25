package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.permission.RolePermissionSnapshot;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.token.RevokeReason;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 角色权限配置原子操作：读取自身/继承权限、覆盖授权并推进权限版本。
 * 核心跳转：PermissionAdminService -> {@link RolePermissionAdministrationDomainService} -> Role/RolePermission 领域服务。
 */
@Service
@RequiredArgsConstructor
public class RolePermissionAdministrationDomainService {

    private final RoleDomainService roleService;
    private final PermissionPointDomainService permissionPointService;
    private final RolePermissionDomainService rolePermissionService;
    private final TokenDomainService tokenService;

    public RolePermissionSnapshot getRolePermissions(String roleCode) {
        roleService.requireByCode(roleCode);
        RolePermissionSnapshot snapshot = new RolePermissionSnapshot();
        snapshot.setRoleCode(roleCode);
        snapshot.setOwn(rolePermissionService.ownByRole(roleCode));
        snapshot.setEffective(rolePermissionService.effectiveByRole(roleCode));
        return snapshot;
    }

    public UpdateRolePermissionsResult updateRolePermissions(
            UpdateRolePermissionsCommand command) {
        AuthRole role = roleService.requireByCode(command.getRoleCode());
        List<String> distinct = distinct(command.getPermissionCodes());
        permissionPointService.requireAllExist(distinct);
        rolePermissionService.replaceOwn(new RolePermissionDomainService.ReplaceCommand(
                command.getRoleCode(), distinct));
        rolePermissionService.bumpPermissionVersionByRole(command.getRoleCode());
        tokenService.revokeAccessByRole(new TokenDomainService.RevokeAccessRoleCommand(
                command.getRoleCode(), RevokeReason.PERMISSION_CHANGED,
                LocalDateTime.now(ZoneOffset.UTC)));
        return new UpdateRolePermissionsResult(role, distinct.size());
    }

    private static List<String> distinct(List<String> source) {
        return source == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(source));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRolePermissionsCommand {

        private String roleCode;
        private List<String> permissionCodes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRolePermissionsResult {

        private AuthRole role;
        private int permissionCount;
    }
}
