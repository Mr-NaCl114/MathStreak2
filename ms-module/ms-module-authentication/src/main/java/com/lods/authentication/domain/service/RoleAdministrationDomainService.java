package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.role.RoleStatus;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.user.AuthUser;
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
 * 角色管理原子规则：等级边界、内置角色保护、占用校验与用户角色变更。
 * 核心跳转：PermissionAdminService -> {@link RoleAdministrationDomainService} -> Role/User/RolePermission 领域服务。
 */
@Service
@RequiredArgsConstructor
public class RoleAdministrationDomainService {

    private static final String SYSTEM_ADMIN = "SYSTEM_ADMIN";

    private final RoleDomainService roleService;
    private final UserDomainService userService;
    private final RolePermissionDomainService rolePermissionService;
    private final TokenDomainService tokenService;

    public AuthRole createRole(CreateRoleCommand command) {
        String roleCode = requireCode(command.getRoleCode());
        int level = requireLevel(command.getRoleLevel(), command.getOperatorRoleCode());
        if (roleService.existsByCode(roleCode)) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_CODE_EXISTS, roleCode);
        }

        AuthRole role = new AuthRole();
        role.setRoleCode(roleCode);
        role.setRoleName(command.getRoleName());
        role.setRoleLevel(level);
        role.setDescription(command.getDescription());
        role.setSortOrder(command.getSortOrder());
        role.setBuiltIn(0);
        role.setStatus(RoleStatus.ACTIVE);
        role.setCreatedAt(command.getNow());
        role.setUpdatedAt(command.getNow());
        role.setVersion(0);
        role.setDeleted(0);
        return roleService.create(role);
    }

    public AuthRole updateRole(UpdateRoleCommand command) {
        AuthRole role = roleService.requireByCode(command.getRoleCode());
        if (command.getRoleName() != null) {
            role.setRoleName(command.getRoleName());
        }
        if (command.getDescription() != null) {
            role.setDescription(command.getDescription());
        }
        if (command.getSortOrder() != null) {
            role.setSortOrder(command.getSortOrder());
        }
        if (!roleService.isBuiltIn(role) && command.getRoleLevel() != null) {
            role.setRoleLevel(requireLevel(command.getRoleLevel(), command.getOperatorRoleCode()));
        }
        role.setUpdatedAt(command.getNow());
        roleService.update(role);
        return role;
    }

    public DeleteRolesResult deleteRoles(DeleteRolesCommand command) {
        List<String> codes = distinct(command.getRoleCodes());
        if (codes.isEmpty()) {
            throw new BizException(AuthErrorCode.AUTH_CODE_LIST_REQUIRED);
        }

        List<AuthRole> roles = new ArrayList<>(codes.size());
        for (String code : codes) {
            roles.add(roleService.requireByCode(code));
        }
        List<String> builtIn = roles.stream()
                .filter(roleService::isBuiltIn)
                .map(AuthRole::getRoleCode)
                .toList();
        if (!builtIn.isEmpty()) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_BUILT_IN_PROTECTED,
                    String.join(", ", builtIn));
        }

        List<String> inUse = userService.roleCodesInUse(codes);
        if (!inUse.isEmpty()) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_IN_USE, String.join(", ", inUse));
        }
        for (AuthRole role : roles) {
            rolePermissionService.deleteByRole(role.getRoleCode());
            roleService.delete(role.getId());
        }
        return new DeleteRolesResult(roles);
    }

    public AssignRoleResult assignRole(AssignRoleCommand command) {
        if (command.getOperatorId().equals(command.getUserId())) {
            throw new BizException(AuthErrorCode.AUTH_SELF_ROLE_CHANGE);
        }
        AuthUser user = userService.requireById(command.getUserId());
        AuthRole role = roleService.requireByCode(command.getRoleCode());
        if (role.getRoleLevel() >= roleService.levelOf(command.getOperatorRoleCode())) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_LEVEL_FORBIDDEN);
        }
        if (SYSTEM_ADMIN.equals(user.getRoleCode()) && !SYSTEM_ADMIN.equals(role.getRoleCode())
                && userService.countByRole(new UserDomainService.CountByRoleCommand(
                SYSTEM_ADMIN, command.getUserId())) == 0) {
            throw new BizException(AuthErrorCode.AUTH_LAST_SYSTEM_ADMIN);
        }

        String previousRole = user.getRoleCode();
        user.setRoleCode(role.getRoleCode());
        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userService.update(user);
        tokenService.revokeAccessBySubject(new TokenDomainService.RevokeSubjectCommand(
                SubjectType.USER, user.getId(), RevokeReason.ROLE_CHANGED,
                LocalDateTime.now(ZoneOffset.UTC)));
        return new AssignRoleResult(user.getId(), user.getUsername(),
                previousRole, role.getRoleCode());
    }

    private int requireLevel(Integer level, String operatorRoleCode) {
        if (level == null) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_LEVEL_REQUIRED);
        }
        int operatorLevel = roleService.levelOf(operatorRoleCode);
        if (level >= operatorLevel) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_LEVEL_TOO_HIGH, operatorLevel);
        }
        return level;
    }

    private static String requireCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(AuthErrorCode.AUTH_ROLE_CODE_REQUIRED);
        }
        return code.trim().toUpperCase();
    }

    private static List<String> distinct(List<String> source) {
        return source == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(source));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRoleCommand {

        private String roleCode;
        private String roleName;
        private Integer roleLevel;
        private String description;
        private Integer sortOrder;
        private String operatorRoleCode;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRoleCommand {

        private String roleCode;
        private String roleName;
        private Integer roleLevel;
        private String description;
        private Integer sortOrder;
        private String operatorRoleCode;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeleteRolesCommand {

        private List<String> roleCodes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeleteRolesResult {

        private List<AuthRole> roles;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssignRoleCommand {

        private Long userId;
        private String roleCode;
        private Long operatorId;
        private String operatorRoleCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssignRoleResult {

        private Long userId;
        private String username;
        private String previousRoleCode;
        private String roleCode;
    }
}
