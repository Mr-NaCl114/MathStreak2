package com.lods.authentication.application.assembler;

import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.service.permission.PermissionAdminService;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.application.model.auth.PageResult;
import com.lods.authentication.application.model.permission.PermissionResult;
import com.lods.authentication.application.model.permission.RolePermissionResult;
import com.lods.authentication.application.model.auth.RoleResult;
import com.lods.authentication.application.model.auth.SecurityLogData;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.application.model.auth.TokenResult;
import com.lods.authentication.application.model.permission.UserPageResult;
import com.lods.authentication.application.model.permission.UserPermissionResult;
import com.lods.authentication.application.model.auth.UserSnapshot;
import com.lods.authentication.application.model.permission.UserSummaryResult;
import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.permission.RolePermissionSnapshot;
import com.lods.authentication.domain.model.audit.SecurityLog;
import com.lods.authentication.domain.model.user.UserPermission;
import com.lods.authentication.domain.model.user.UserSummary;
import com.lods.authentication.domain.model.session.VerifiedSession;
import com.lods.authentication.domain.service.PermissionAdministrationDomainService;
import com.lods.authentication.domain.service.RefreshTokenDomainService;
import com.lods.authentication.domain.service.RoleAdministrationDomainService;
import com.lods.authentication.domain.service.RolePermissionAdministrationDomainService;
import com.lods.authentication.domain.service.SessionVerificationDomainService;
import com.lods.authentication.domain.service.TokenDomainService;
import com.lods.authentication.domain.service.UserAuthenticationDomainService;
import com.lods.authentication.domain.service.UserPermissionAdministrationDomainService;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * 应用层值对象与 domain 命令/模型的隐式转换。
 * 核心跳转：ApplicationService -> {@link DomainAssembler} -> Domain。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DomainAssembler {

    UserAuthenticationDomainService.AuthenticateCommand toDomain(
            AuthApplicationService.AuthenticateInput source);

    AuthApplicationService.AuthenticatedAccount toResult(
            UserAuthenticationDomainService.AuthenticationResult source);

    UserSnapshot toResult(AuthUser source);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ipHash", ignore = true)
    @Mapping(target = "userAgentHash", ignore = true)
    @Mapping(target = "convertedUserId", ignore = true)
    GuestIdentity toDomain(AuthApplicationService.GuestWrite source);

    AuthToken toDomain(AuthApplicationService.TokenWrite source);

    TokenResult toResult(AuthToken source);

    RefreshTokenDomainService.ConsumeCommand toDomain(
            AuthApplicationService.RefreshInput source);

    AuthApplicationService.RefreshContext toResult(
            RefreshTokenDomainService.RefreshContext source);

    TokenDomainService.RevokeAccessCommand toDomain(
            AuthApplicationService.RevokeAccessInput source);

    TokenDomainService.RevokeSubjectCommand toDomain(
            AuthApplicationService.RevokeSubjectInput source);

    SessionVerificationDomainService.VerifyCommand toDomain(
            SessionApplicationService.VerifySessionInput source);

    SessionResult toResult(VerifiedSession source);

    @Mapping(target = "ip", source = "clientIp")
    SecurityLog toDomain(SecurityLogData source);

    @Mapping(target = "builtIn", source = "builtIn", qualifiedByName = "flag")
    RoleResult toResult(AuthRole source);

    List<RoleResult> toRoleResults(List<AuthRole> source);

    @Mapping(target = "code", source = "permissionCode")
    @Mapping(target = "name", source = "permissionName")
    @Mapping(target = "type", source = "permType")
    @Mapping(target = "module", source = "moduleCode")
    @Mapping(target = "requiresApproval", source = "requiresApproval", qualifiedByName = "flag")
    PermissionResult toResult(AuthPermission source);

    List<PermissionResult> toPermissionResults(List<AuthPermission> source);

    @Mapping(target = "code", source = "permissionCode")
    @Mapping(target = "name", source = "permissionName")
    PageResult toPage(AuthPermission source);

    List<PageResult> toPages(List<AuthPermission> source);

    RolePermissionResult toResult(RolePermissionSnapshot source);

    UserPermissionResult toResult(UserPermission source);

    List<UserPermissionResult> toUserPermissionResults(List<UserPermission> source);

    UserSummaryResult toResult(UserSummary source);

    List<UserSummaryResult> toSummaryResults(List<UserSummary> source);

    UserPageResult toResult(UserPermissionAdministrationDomainService.UserPageResult source);

    RoleAdministrationDomainService.CreateRoleCommand toDomain(
            PermissionAdminService.CreateRoleInput source);

    RoleAdministrationDomainService.UpdateRoleCommand toDomain(
            PermissionAdminService.UpdateRoleInput source);

    RoleAdministrationDomainService.DeleteRolesCommand toDomain(
            PermissionAdminService.DeleteRolesCommand source);

    RoleAdministrationDomainService.AssignRoleCommand toDomain(
            PermissionAdminService.AssignRoleInput source);

    PermissionAdministrationDomainService.CreatePermissionCommand toDomain(
            PermissionAdminService.CreatePermissionInput source);

    PermissionAdministrationDomainService.UpdatePermissionCommand toDomain(
            PermissionAdminService.UpdatePermissionInput source);

    PermissionAdministrationDomainService.DeletePermissionsCommand toDomain(
            PermissionAdminService.DeletePermissionsCommand source);

    UserPermissionAdministrationDomainService.ListUsersQuery toDomain(
            PermissionAdminService.ListUsersQuery source);

    UserPermissionAdministrationDomainService.UpdateUserPermissionsCommand toDomain(
            PermissionAdminService.UpdateUserPermissionsInput source);

    RolePermissionAdministrationDomainService.UpdateRolePermissionsCommand toDomain(
            PermissionAdminService.UpdateRolePermissionsCommand source);

    List<UserPermissionAdministrationDomainService.UserPermissionItem> toDomainItems(
            List<PermissionAdminService.UserPermissionItem> source);

    @Named("flag")
    default boolean toFlag(Integer value) {
        return value != null && value == 1;
    }
}
