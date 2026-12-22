package com.lods.authentication.domain.assembler;

import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.audit.SecurityLog;
import com.lods.authentication.domain.model.user.UserPermission;
import com.lods.authentication.domain.model.user.UserSummary;
import com.lods.authentication.infrastructure.model.permission.AuthPermissionRecord;
import com.lods.authentication.infrastructure.model.role.AuthRoleRecord;
import com.lods.authentication.infrastructure.model.token.AuthTokenRecord;
import com.lods.authentication.infrastructure.model.user.AuthUserRecord;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRecord;
import com.lods.authentication.infrastructure.model.audit.SecurityLogRecord;
import com.lods.authentication.infrastructure.model.user.UserPermissionRecord;
import com.lods.authentication.infrastructure.model.user.UserSummaryRecord;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * 领域对象与基础设施仓储记录的隐式转换。
 * 核心跳转：DomainService -> {@link RepoAssembler} -> Repository。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RepoAssembler {

    AuthUserRecord toRecord(AuthUser source);

    AuthUser toModel(AuthUserRecord source);

    AuthRoleRecord toRecord(AuthRole source);

    AuthRole toModel(AuthRoleRecord source);

    List<AuthRole> toRoles(List<AuthRoleRecord> source);

    AuthPermissionRecord toRecord(AuthPermission source);

    AuthPermission toModel(AuthPermissionRecord source);

    List<AuthPermission> toPermissions(List<AuthPermissionRecord> source);

    AuthTokenRecord toRecord(AuthToken source);

    AuthToken toModel(AuthTokenRecord source);

    GuestIdentityRecord toRecord(GuestIdentity source);

    GuestIdentity toModel(GuestIdentityRecord source);

    UserPermissionRecord toRecord(UserPermission source);

    List<UserPermissionRecord> toPermissionRecords(List<UserPermission> source);

    UserPermission toModel(UserPermissionRecord source);

    List<UserPermission> toUserPermissions(List<UserPermissionRecord> source);

    SecurityLogRecord toRecord(SecurityLog source);

    UserSummary toModel(UserSummaryRecord source);

    List<UserSummary> toSummaries(List<UserSummaryRecord> source);
}
