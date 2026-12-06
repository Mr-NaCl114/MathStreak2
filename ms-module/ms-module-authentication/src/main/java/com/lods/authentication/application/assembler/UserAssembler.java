package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.UserPermission;
import com.lods.authentication.domain.model.UserSummaryRow;
import com.lods.authentication.interfaces.dto.UpdateUserPermissionsRequest;
import com.lods.authentication.interfaces.dto.UserPermissionResponse;
import com.lods.authentication.interfaces.dto.UserSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 人员与用户级授权在各层之间的对象转换。
 */
@Mapper(componentModel = "spring")
public interface UserAssembler {

    UserSummaryResponse toSummary(UserSummaryRow row);

    List<UserSummaryResponse> toSummaries(List<UserSummaryRow> rows);

    UserPermissionResponse toResponse(UserPermission entity);

    List<UserPermissionResponse> toResponses(List<UserPermission> entities);

    /** 新建用户级授权：effect 与 scope 已由调用方按业务规则归一 */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", source = "userId")
    @Mapping(target = "permissionCode", source = "item.permissionCode")
    @Mapping(target = "effect", source = "effect")
    @Mapping(target = "scopeType", source = "scopeType")
    @Mapping(target = "scopeValue", source = "scopeValue")
    @Mapping(target = "grantedBy", source = "grantedBy")
    @Mapping(target = "expireAt", ignore = true)
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    @Mapping(target = "version", constant = "0")
    UserPermission toNewUserPermission(UpdateUserPermissionsRequest.Item item, Long userId, String effect,
                                       String scopeType, String scopeValue, Long grantedBy,
                                       LocalDateTime now);
}
