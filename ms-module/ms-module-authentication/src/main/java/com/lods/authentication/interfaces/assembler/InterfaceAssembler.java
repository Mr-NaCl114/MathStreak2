package com.lods.authentication.interfaces.assembler;

import com.lods.authentication.application.model.auth.Actor;
import com.lods.authentication.application.model.auth.IssuedTokensResult;
import com.lods.authentication.application.model.auth.PageResult;
import com.lods.authentication.application.model.auth.RoleResult;
import com.lods.authentication.application.model.permission.*;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.application.model.system.AuthProbeResult;
import com.lods.authentication.application.model.system.PingResult;
import com.lods.authentication.application.model.system.ProbeDetail;
import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.service.permission.PermissionAdminService;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.interfaces.model.auth.*;
import com.lods.authentication.interfaces.model.permission.*;
import com.lods.types.auth.BearerSession;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.*;

/**
 * 接口层 DTO/请求上下文与 application 值对象的隐式转换。
 * 核心跳转：Controller/Filter -> {@link InterfaceAssembler} -> ApplicationService。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface InterfaceAssembler {

    Actor toActor(WebActor source);

    WebActor toWebActor(SessionResult source);

    default WebActor toWebActor(BearerSession source) {
        if (ObjectUtils.isEmpty(source)
                || !ObjectUtils.allNotNull(
                        source.getSubjectId(), source.getPermissionVersion())
                || StringUtils.isBlank(source.getSubjectType())
                || StringUtils.isBlank(source.getRoleCode())
                || StringUtils.isBlank(source.getJti())) {
            throw new BizException(AuthErrorCode.AUTH_SESSION_INVALID);
        }
        SubjectType subjectType;
        try {
            subjectType = SubjectType.valueOf(source.getSubjectType());
        } catch (IllegalArgumentException exception) {
            throw new BizException(AuthErrorCode.AUTH_SESSION_INVALID);
        }
        Set<String> permissions = ObjectUtils.isEmpty(source.getPermissions())
                ? Set.of()
                : Set.copyOf(new LinkedHashSet<>(source.getPermissions()));
        return new WebActor(source.getSubjectId(), subjectType, source.getRoleCode(),
                source.getPermissionVersion(), source.getJti(), source.getDisplayName(),
                permissions);
    }

    AuthApplicationService.GuestCommand toCommand(AuthInputs.Guest source);

    AuthApplicationService.LoginCommand toCommand(AuthInputs.Login source);

    AuthApplicationService.RefreshCommand toCommand(AuthInputs.Refresh source);

    AuthApplicationService.LogoutCommand toLogoutCommand(AuthInputs.Authenticated source);

    AuthApplicationService.MeQuery toMeQuery(AuthInputs.Authenticated source);

    AuthApplicationService.PagesQuery toPagesQuery(AuthInputs.Authenticated source);

    AuthApplicationService.WsTicketCommand toCommand(AuthInputs.WsTicket source);

    SessionApplicationService.AccessTokenCommand toCommand(String rawToken);

    PermissionAdminService.CreateRoleCommand toCommand(PermissionInputs.RoleCreate source);

    PermissionAdminService.UpdateRoleCommand toCommand(PermissionInputs.RoleUpdate source);

    @Mapping(target = "roleCodes", source = "codes")
    PermissionAdminService.DeleteRolesCommand toDeleteRolesCommand(
            PermissionInputs.CodeBatch source);

    PermissionAdminService.DeletePermissionsCommand toDeletePermissionsCommand(
            PermissionInputs.CodeBatch source);

    PermissionAdminService.UpdateRolePermissionsCommand toCommand(
            PermissionInputs.RolePermissionUpdate source);

    PermissionAdminService.CreatePermissionCommand toCommand(
            PermissionInputs.PermissionCreate source);

    PermissionAdminService.UpdatePermissionCommand toCommand(
            PermissionInputs.PermissionUpdate source);

    PermissionAdminService.ListUsersQuery toCommand(PermissionInputs.UserList source);

    PermissionAdminService.AssignRoleCommand toCommand(PermissionInputs.AssignRole source);

    PermissionAdminService.UpdateUserPermissionsCommand toCommand(
            PermissionInputs.UserPermissionUpdate source);

    List<PermissionAdminService.UserPermissionItem> toUserPermissionItems(
            List<PermissionInputs.PermissionOverride> source);

    TokenResponse toResponse(IssuedTokensResult source);

    WsTicketResponse toResponse(AuthApplicationService.WsTicketResult source);

    MeResponse toResponse(AuthApplicationService.MeResult source);

    PageResponse toResponse(PageResult source);

    List<PageResponse> toPageResponses(List<PageResult> source);

    RoleResponse toResponse(RoleResult source);

    List<RoleResponse> toRoleResponses(List<RoleResult> source);

    PermissionResponse toResponse(PermissionResult source);

    List<PermissionResponse> toPermissionResponses(List<PermissionResult> source);

    RolePermissionResponse toResponse(RolePermissionResult source);

    UserPageResponse toResponse(UserPageResult source);

    UserSummaryResponse toResponse(UserSummaryResult source);

    UserPermissionResponse toResponse(UserPermissionResult source);

    List<UserPermissionResponse> toUserPermissionResponses(List<UserPermissionResult> source);

    default Map<String, Object> toPingResponse(PingResult result) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", result.getService());
        body.put("time", result.getTime());
        return body;
    }

    default Map<String, Object> toProbeResponse(AuthProbeResult result) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mysql", toProbeDetail(result.getMysql()));
        body.put("redis", toProbeDetail(result.getRedis()));
        body.put("kafka", toProbeDetail(result.getKafka()));
        body.put("config", toProbeDetail(result.getConfig()));
        return body;
    }

    default Map<String, Object> toProbeDetail(ProbeDetail detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", detail.getStatus());
        body.put("detail", detail.getDetail());
        body.put("costMs", detail.getCostMs());
        return body;
    }
}
