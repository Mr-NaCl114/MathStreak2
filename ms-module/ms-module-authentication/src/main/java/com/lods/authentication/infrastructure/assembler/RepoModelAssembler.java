package com.lods.authentication.infrastructure.assembler;

import com.lods.authentication.infrastructure.model.permission.AuthPermissionRecord;
import com.lods.authentication.infrastructure.model.permission.AuthPermissionRow;
import com.lods.authentication.infrastructure.model.role.AuthRoleRecord;
import com.lods.authentication.infrastructure.model.role.AuthRoleRow;
import com.lods.authentication.infrastructure.model.token.AuthTokenRecord;
import com.lods.authentication.infrastructure.model.token.AuthTokenRow;
import com.lods.authentication.infrastructure.model.user.AuthUserRecord;
import com.lods.authentication.infrastructure.model.user.AuthUserRow;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRecord;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRow;
import com.lods.authentication.infrastructure.model.audit.SecurityLogRecord;
import com.lods.authentication.infrastructure.model.audit.SecurityLogRow;
import com.lods.authentication.infrastructure.model.user.UserPermissionRecord;
import com.lods.authentication.infrastructure.model.user.UserPermissionRow;
import com.lods.authentication.infrastructure.model.user.UserSummaryRecord;
import com.lods.authentication.infrastructure.model.user.UserSummaryRow;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * 数据库 Row 与仓储 Record 的转换。
 * 核心跳转：Repository -> {@link RepoModelAssembler} -> MyBatis Row/仓储 Record。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RepoModelAssembler {

    AuthUserRecord toRecord(AuthUserRow row);

    AuthUserRow toRow(AuthUserRecord record);

    AuthRoleRecord toRecord(AuthRoleRow row);

    AuthRoleRow toRow(AuthRoleRecord record);

    List<AuthRoleRecord> toRoleRecords(List<AuthRoleRow> rows);

    AuthPermissionRecord toRecord(AuthPermissionRow row);

    AuthPermissionRow toRow(AuthPermissionRecord record);

    List<AuthPermissionRecord> toAuthPermissionRecords(List<AuthPermissionRow> rows);

    AuthTokenRecord toRecord(AuthTokenRow row);

    AuthTokenRow toRow(AuthTokenRecord record);

    GuestIdentityRecord toRecord(GuestIdentityRow row);

    GuestIdentityRow toRow(GuestIdentityRecord record);

    UserPermissionRecord toRecord(UserPermissionRow row);

    UserPermissionRow toRow(UserPermissionRecord record);

    List<UserPermissionRecord> toUserPermissionRecords(List<UserPermissionRow> rows);

    SecurityLogRow toRow(SecurityLogRecord record);

    UserSummaryRecord toRecord(UserSummaryRow row);

    List<UserSummaryRecord> toSummaryRecords(List<UserSummaryRow> rows);
}
