package com.lods.authentication.application.service.permission;

import com.lods.authentication.application.assembler.DomainAssembler;
import com.lods.authentication.application.model.auth.Actor;
import com.lods.authentication.application.model.auth.PageResult;
import com.lods.authentication.application.model.permission.PermissionResult;
import com.lods.authentication.application.model.permission.RolePermissionResult;
import com.lods.authentication.application.model.auth.RoleResult;
import com.lods.authentication.application.model.auth.SecurityLogData;
import com.lods.authentication.application.model.permission.UserPageResult;
import com.lods.authentication.application.model.permission.UserPermissionResult;
import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.service.PermissionAdministrationDomainService;
import com.lods.authentication.domain.service.PermissionPointDomainService;
import com.lods.authentication.domain.service.RoleAdministrationDomainService;
import com.lods.authentication.domain.service.RoleDomainService;
import com.lods.authentication.domain.service.RolePermissionAdministrationDomainService;
import com.lods.authentication.domain.service.SecurityLogDomainService;
import com.lods.authentication.domain.service.UserPermissionAdministrationDomainService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * 角色、权限点与人员管理用例编排：应用命令转换、domain 原子调用、结果收集与审计。
 * 核心跳转：PermissionController/UserController -> {@link PermissionAdminService} -> domain administration services。
 */
@Service
@RequiredArgsConstructor
public class PermissionAdminService {

    private final RoleDomainService roleService;
    private final PermissionPointDomainService permissionPointService;
    private final RoleAdministrationDomainService roleAdministrationService;
    private final PermissionAdministrationDomainService permissionAdministrationService;
    private final RolePermissionAdministrationDomainService rolePermissionAdministrationService;
    private final UserPermissionAdministrationDomainService userAdministrationService;
    private final SecurityLogDomainService securityLogService;
    private final DomainAssembler domainAssembler;

    public List<RoleResult> listRoles() {
        return domainAssembler.toRoleResults(roleService.listAll());
    }

    public List<PermissionResult> listPermissions() {
        return domainAssembler.toPermissionResults(permissionPointService.listActive());
    }

    public List<PageResult> listPages() {
        return domainAssembler.toPages(permissionPointService.listPages());
    }

    public RolePermissionResult getRolePermissions(String roleCode) {
        return domainAssembler.toResult(
                rolePermissionAdministrationService.getRolePermissions(roleCode));
    }

    @Transactional
    public void updateRolePermissions(UpdateRolePermissionsCommand command) {
        RolePermissionAdministrationDomainService.UpdateRolePermissionsResult result =
                rolePermissionAdministrationService.updateRolePermissions(
                        domainAssembler.toDomain(command));
        AuthRole role = result.getRole();
        writeLog(SecurityLogEventType.PERMISSION_CHANGED, role.getId(), role.getRoleCode(),
                "{\"roleCode\":\"" + role.getRoleCode() + "\",\"count\":"
                        + result.getPermissionCount() + "}", command.getActor());
    }

    @Transactional
    public RoleResult createRole(CreateRoleCommand command) {
        Actor actor = requireActor(command.getActor());
        AuthRole role = roleAdministrationService.createRole(domainAssembler.toDomain(
                new CreateRoleInput(command.getRoleCode(), command.getRoleName(),
                        command.getRoleLevel(), command.getDescription(), command.getSortOrder(),
                        actor.getRoleCode(), utcNow())));
        writeLog(SecurityLogEventType.ROLE_CREATED, role.getId(), role.getRoleCode(),
                "{\"roleCode\":\"" + role.getRoleCode() + "\",\"roleLevel\":"
                        + role.getRoleLevel() + "}", actor);
        return domainAssembler.toResult(role);
    }

    @Transactional
    public RoleResult updateRole(UpdateRoleCommand command) {
        Actor actor = requireActor(command.getActor());
        AuthRole role = roleAdministrationService.updateRole(domainAssembler.toDomain(
                new UpdateRoleInput(command.getRoleCode(), command.getRoleName(),
                        command.getRoleLevel(), command.getDescription(), command.getSortOrder(),
                        actor.getRoleCode(), utcNow())));
        writeLog(SecurityLogEventType.ROLE_UPDATED, role.getId(), role.getRoleCode(),
                "{\"roleCode\":\"" + role.getRoleCode() + "\"}", actor);
        return domainAssembler.toResult(role);
    }

    @Transactional
    public void deleteRoles(DeleteRolesCommand command) {
        RoleAdministrationDomainService.DeleteRolesResult result =
                roleAdministrationService.deleteRoles(domainAssembler.toDomain(command));
        for (AuthRole role : result.getRoles()) {
            writeLog(SecurityLogEventType.ROLE_DELETED, role.getId(), role.getRoleCode(),
                    "{\"roleCode\":\"" + role.getRoleCode() + "\"}", command.getActor());
        }
    }

    @Transactional
    public PermissionResult createPermission(CreatePermissionCommand command) {
        AuthPermission permission = permissionAdministrationService.createPermission(
                domainAssembler.toDomain(new CreatePermissionInput(
                        command.getCode(), command.getName(), command.getType(),
                        command.getModule(), command.getAction(), command.getRiskLevel(),
                        command.getRequiresApproval(), command.getPageKey(),
                        command.getSortOrder(), command.getDescription(), utcNow())));
        writeLog(SecurityLogEventType.PERMISSION_POINT_CREATED, permission.getId(),
                permission.getPermissionCode(), "{\"code\":\""
                        + permission.getPermissionCode() + "\",\"type\":\""
                        + permission.getPermType().name() + "\"}", command.getActor());
        return domainAssembler.toResult(permission);
    }

    @Transactional
    public PermissionResult updatePermission(UpdatePermissionCommand command) {
        AuthPermission permission = permissionAdministrationService.updatePermission(
                domainAssembler.toDomain(new UpdatePermissionInput(
                        command.getCode(), command.getName(), command.getType(),
                        command.getModule(), command.getAction(), command.getRiskLevel(),
                        command.getRequiresApproval(), command.getPageKey(),
                        command.getSortOrder(), command.getDescription(), utcNow())));
        writeLog(SecurityLogEventType.PERMISSION_POINT_UPDATED, permission.getId(),
                permission.getPermissionCode(), "{\"code\":\""
                        + permission.getPermissionCode() + "\",\"type\":\""
                        + permission.getPermType().name() + "\"}", command.getActor());
        return domainAssembler.toResult(permission);
    }

    @Transactional
    public void deletePermissions(DeletePermissionsCommand command) {
        PermissionAdministrationDomainService.DeletePermissionsResult result =
                permissionAdministrationService.deletePermissions(
                        domainAssembler.toDomain(command));
        for (AuthPermission permission : result.getPermissions()) {
            writeLog(SecurityLogEventType.PERMISSION_POINT_DELETED, permission.getId(),
                    permission.getPermissionCode(), "{\"code\":\""
                            + permission.getPermissionCode() + "\"}", command.getActor());
        }
    }

    public UserPageResult listUsers(ListUsersQuery query) {
        return domainAssembler.toResult(userAdministrationService.listUsers(
                domainAssembler.toDomain(query)));
    }

    @Transactional
    public void assignRole(AssignRoleCommand command) {
        Actor actor = requireActor(command.getActor());
        RoleAdministrationDomainService.AssignRoleResult result =
                roleAdministrationService.assignRole(domainAssembler.toDomain(
                        new AssignRoleInput(command.getUserId(), command.getRoleCode(),
                                actor.getSubjectId(), actor.getRoleCode())));
        writeLog(SecurityLogEventType.ROLE_CHANGED, result.getUserId(), result.getUsername(),
                "{\"from\":\"" + result.getPreviousRoleCode() + "\",\"to\":\""
                        + result.getRoleCode() + "\"}", actor);
    }

    public List<UserPermissionResult> getUserPermissions(Long userId) {
        return domainAssembler.toUserPermissionResults(
                userAdministrationService.getUserPermissions(userId));
    }

    @Transactional
    public void updateUserPermissions(UpdateUserPermissionsCommand command) {
        Actor actor = requireActor(command.getActor());
        UserPermissionAdministrationDomainService.UpdateUserPermissionsResult result =
                userAdministrationService.updateUserPermissions(domainAssembler.toDomain(
                        new UpdateUserPermissionsInput(command.getUserId(), actor.getSubjectId(),
                                domainAssembler.toDomainItems(command.getOverrides()), utcNow())));
        writeLog(SecurityLogEventType.PERMISSION_CHANGED, command.getUserId(),
                result.getUser().getUsername(),
                "{\"overrides\":" + result.getRequestedItems().size() + "}", actor);
    }

    private void writeLog(SecurityLogEventType eventType, Long subjectId,
                          String identifier, String detail, Actor actor) {
        Actor operator = requireActor(actor);
        securityLogService.append(domainAssembler.toDomain(new SecurityLogData(
                null, eventType, SubjectType.USER, subjectId, identifier, operator.getSubjectId(),
                SecurityLogResult.SUCCESS, null, detail, null, null, utcNow())));
    }

    private static Actor requireActor(Actor actor) {
        if (actor == null) {
            throw new BizException(AuthErrorCode.AUTH_UNAUTHENTICATED);
        }
        return actor;
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRolePermissionsCommand {

        private String roleCode;
        private List<String> permissionCodes;
        private Actor actor;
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
        private Actor actor;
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
        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeleteRolesCommand {

        private List<String> roleCodes;
        private Actor actor;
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
        private Actor actor;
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
        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeletePermissionsCommand {

        private List<String> codes;
        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListUsersQuery {

        private String keyword;
        private int pageNo;
        private int pageSize;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssignRoleCommand {

        private Long userId;
        private String roleCode;
        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateUserPermissionsCommand {

        private Long userId;
        private List<UserPermissionItem> overrides;
        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserPermissionItem {

        private String permissionCode;
        private GrantEffect effect;
        private PermissionScopeType scopeType;
        private String scopeValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRoleInput {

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
    public static class UpdateRoleInput {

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
    public static class CreatePermissionInput {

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
    public static class UpdatePermissionInput {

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
    public static class AssignRoleInput {

        private Long userId;
        private String roleCode;
        private Long operatorId;
        private String operatorRoleCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateUserPermissionsInput {

        private Long userId;
        private Long operatorId;
        private List<UserPermissionAdministrationDomainService.UserPermissionItem> overrides;
        private LocalDateTime now;
    }
}
