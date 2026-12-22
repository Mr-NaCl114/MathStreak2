package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.permission.PermissionStatus;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.permission.AuthPermission;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 权限点管理原子规则：编码唯一、类型归一、页面标识占用与角色引用保护。
 * 核心跳转：PermissionAdminService -> {@link PermissionAdministrationDomainService} -> Permission/RolePermission 领域服务。
 */
@Service
@RequiredArgsConstructor
public class PermissionAdministrationDomainService {

    private final PermissionPointDomainService permissionPointService;
    private final RolePermissionDomainService rolePermissionService;

    public AuthPermission createPermission(CreatePermissionCommand command) {
        String code = requireCode(command.getCode());
        if (permissionPointService.existsByCode(code)) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_CODE_EXISTS, code);
        }
        ResolvedPermission resolved = resolve(command.getType(), null, code,
                command.getPageKey(), command.getModule(), command.getAction(),
                command.getRiskLevel());

        AuthPermission permission = new AuthPermission();
        permission.setPermissionCode(code);
        permission.setPermissionName(command.getName());
        permission.setPermType(resolved.getType());
        if (resolved.getPageKey() != null) {
            permission.setPageKey(resolved.getPageKey());
        }
        permission.setModuleCode(resolved.getModule());
        permission.setActionCode(resolved.getAction());
        permission.setRiskLevel(resolved.getRiskLevel());
        permission.setRequiresApproval(Boolean.TRUE.equals(command.getRequiresApproval()) ? 1 : 0);
        permission.setSortOrder(command.getSortOrder() == null ? 0 : command.getSortOrder());
        if (command.getDescription() != null) {
            permission.setDescription(command.getDescription());
        }
        permission.setStatus(PermissionStatus.ACTIVE);
        permission.setCreatedAt(command.getNow());
        permission.setUpdatedAt(command.getNow());
        permission.setVersion(0);
        permission.setDeleted(0);
        return permissionPointService.create(permission);
    }

    public AuthPermission updatePermission(UpdatePermissionCommand command) {
        AuthPermission permission = permissionPointService.requireByCode(command.getCode());
        ResolvedPermission resolved = resolve(command.getType(), permission.getPermType(),
                command.getCode(), command.getPageKey(), command.getModule(),
                command.getAction(), command.getRiskLevel());

        permission.setPermissionName(command.getName());
        permission.setPermType(resolved.getType());
        if (resolved.getPageKey() != null) {
            permission.setPageKey(resolved.getPageKey());
        }
        permission.setModuleCode(resolved.getModule());
        permission.setActionCode(resolved.getAction());
        permission.setRiskLevel(resolved.getRiskLevel());
        permission.setRequiresApproval(Boolean.TRUE.equals(command.getRequiresApproval()) ? 1 : 0);
        permission.setSortOrder(command.getSortOrder() == null ? 0 : command.getSortOrder());
        if (command.getDescription() != null) {
            permission.setDescription(command.getDescription());
        }
        permission.setUpdatedAt(command.getNow());
        permissionPointService.update(permission);
        return permission;
    }

    public DeletePermissionsResult deletePermissions(DeletePermissionsCommand command) {
        List<String> targets = distinct(command.getCodes());
        if (targets.isEmpty()) {
            throw new BizException(AuthErrorCode.AUTH_CODE_LIST_REQUIRED);
        }
        for (String code : targets) {
            permissionPointService.requireByCode(code);
        }
        List<String> roles = rolePermissionService.rolesByPermissionCodes(targets);
        if (!roles.isEmpty()) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_POINT_IN_USE,
                    String.join(", ", roles));
        }

        List<AuthPermission> deleted = new ArrayList<>(targets.size());
        for (String code : targets) {
            AuthPermission permission = permissionPointService.requireByCode(code);
            permissionPointService.delete(permission.getId());
            deleted.add(permission);
        }
        return new DeletePermissionsResult(deleted);
    }

    private ResolvedPermission resolve(PermissionType requestedType, PermissionType currentType,
                                       String code, String pageKeyValue, String moduleValue,
                                       String actionValue, RiskLevel riskLevelValue) {
        PermissionType type = requestedType == null ? currentType : requestedType;
        if (type == null) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_TYPE_REQUIRED);
        }
        RiskLevel riskLevel = riskLevelValue == null ? RiskLevel.LOW : riskLevelValue;
        if (type == PermissionType.PAGE) {
            String pageKey = pageKeyValue == null ? "" : pageKeyValue.trim();
            if (pageKey.isEmpty()) {
                throw new BizException(AuthErrorCode.AUTH_PAGE_KEY_REQUIRED);
            }
            if (permissionPointService.pageKeyTaken(
                    new PermissionPointDomainService.PageKeyCommand(pageKey, code))) {
                throw new BizException(AuthErrorCode.AUTH_PAGE_KEY_EXISTS, pageKey);
            }
            return new ResolvedPermission(type, pageKey,
                    blankTo(moduleValue, "PAGE"), blankTo(actionValue, "VIEW"), riskLevel);
        }
        if (moduleValue == null || moduleValue.isBlank()
                || actionValue == null || actionValue.isBlank()) {
            throw new BizException(AuthErrorCode.AUTH_API_SCOPE_REQUIRED);
        }
        return new ResolvedPermission(type, null,
                moduleValue.trim().toUpperCase(), actionValue.trim().toUpperCase(), riskLevel);
    }

    private static String requireCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_CODE_REQUIRED);
        }
        return code.trim().toUpperCase();
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim().toUpperCase();
    }

    private static List<String> distinct(List<String> source) {
        return source == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(source));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    private static class ResolvedPermission {

        private PermissionType type;
        private String pageKey;
        private String module;
        private String action;
        private RiskLevel riskLevel;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreatePermissionCommand {

        private String code;
        private String name;
        private PermissionType type;
        private String module;
        private String action;
        private RiskLevel riskLevel;
        private Boolean requiresApproval;
        private String pageKey;
        private Integer sortOrder;
        private String description;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdatePermissionCommand {

        private String code;
        private String name;
        private PermissionType type;
        private String module;
        private String action;
        private RiskLevel riskLevel;
        private Boolean requiresApproval;
        private String pageKey;
        private Integer sortOrder;
        private String description;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeletePermissionsCommand {

        private List<String> codes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeletePermissionsResult {

        private List<AuthPermission> permissions;
    }
}
