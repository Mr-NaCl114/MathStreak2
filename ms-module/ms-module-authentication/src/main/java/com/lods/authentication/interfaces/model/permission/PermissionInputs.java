package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import com.lods.authentication.interfaces.model.auth.WebActor;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 角色、权限点和用户授权能力的接口输入值对象。
 */
public final class PermissionInputs {

    private PermissionInputs() {
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoleCreate {

        private String roleCode;
        private String roleName;
        private Integer roleLevel;
        private String description;
        private Integer sortOrder;
        private WebActor actor;

        public static RoleCreate from(RoleSaveRequest request, WebActor actor) {
            return new RoleCreate(request.getRoleCode(), request.getRoleName(),
                    request.getRoleLevel(), request.getDescription(),
                    request.getSortOrder(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoleUpdate {

        private String roleCode;
        private String roleName;
        private Integer roleLevel;
        private String description;
        private Integer sortOrder;
        private WebActor actor;

        public static RoleUpdate from(String roleCode, RoleSaveRequest request, WebActor actor) {
            return new RoleUpdate(roleCode, request.getRoleName(), request.getRoleLevel(),
                    request.getDescription(), request.getSortOrder(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CodeBatch {

        private List<String> codes;
        private WebActor actor;

        public static CodeBatch from(BatchCodesRequest request, WebActor actor) {
            return new CodeBatch(request.getCodes(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RolePermissionUpdate {

        private String roleCode;
        private List<String> permissionCodes;
        private WebActor actor;

        public static RolePermissionUpdate from(String roleCode,
                                                UpdateRolePermissionsRequest request,
                                                WebActor actor) {
            return new RolePermissionUpdate(roleCode, request.getPermissionCodes(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionCreate {

        private String code;
        private String name;
        private com.lods.authentication.domain.model.permission.PermissionType type;
        private String module;
        private String action;
        private com.lods.authentication.domain.model.permission.RiskLevel riskLevel;
        private Boolean requiresApproval;
        private String pageKey;
        private Integer sortOrder;
        private String description;
        private WebActor actor;

        public static PermissionCreate from(PermissionSaveRequest request, WebActor actor) {
            return new PermissionCreate(request.getCode(), request.getName(), request.getType(),
                    request.getModule(), request.getAction(), request.getRiskLevel(),
                    request.getRequiresApproval(), request.getPageKey(), request.getSortOrder(),
                    request.getDescription(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionUpdate {

        private String code;
        private String name;
        private com.lods.authentication.domain.model.permission.PermissionType type;
        private String module;
        private String action;
        private com.lods.authentication.domain.model.permission.RiskLevel riskLevel;
        private Boolean requiresApproval;
        private String pageKey;
        private Integer sortOrder;
        private String description;
        private WebActor actor;

        public static PermissionUpdate from(String code, PermissionSaveRequest request,
                                            WebActor actor) {
            return new PermissionUpdate(code, request.getName(), request.getType(),
                    request.getModule(), request.getAction(), request.getRiskLevel(),
                    request.getRequiresApproval(), request.getPageKey(), request.getSortOrder(),
                    request.getDescription(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserList {

        private String keyword;
        private int pageNo;
        private int pageSize;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssignRole {

        private Long userId;
        private String roleCode;
        private WebActor actor;

        public static AssignRole from(Long userId, AssignRoleRequest request, WebActor actor) {
            return new AssignRole(userId, request.getRoleCode(), actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserPermissionUpdate {

        private Long userId;
        private List<PermissionOverride> overrides;
        private WebActor actor;

        public static UserPermissionUpdate from(Long userId,
                                                UpdateUserPermissionsRequest request,
                                                WebActor actor) {
            List<PermissionOverride> items = request.getOverrides() == null
                    ? List.of()
                    : request.getOverrides().stream()
                    .map(PermissionOverride::from)
                    .toList();
            return new UserPermissionUpdate(userId, items, actor);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionOverride {

        private String permissionCode;
        private GrantEffect effect;
        private PermissionScopeType scopeType;
        private String scopeValue;

        public static PermissionOverride from(UpdateUserPermissionsRequest.Item item) {
            return new PermissionOverride(item.getPermissionCode(), item.getEffect(),
                    item.getScopeType(), item.getScopeValue());
        }
    }
}
