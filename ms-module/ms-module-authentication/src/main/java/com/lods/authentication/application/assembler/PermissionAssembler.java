package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.AuthPermission;
import com.lods.authentication.interfaces.dto.PageResponse;
import com.lods.authentication.interfaces.dto.PermissionResponse;
import com.lods.authentication.interfaces.dto.PermissionSaveRequest;
import org.mapstruct.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 权限点（页面资源 + API 能力）在各层之间的对象转换。
 */
@Mapper(componentModel = "spring")
public interface PermissionAssembler {

    @Mapping(target = "code", source = "permissionCode")
    @Mapping(target = "name", source = "permissionName")
    @Mapping(target = "type", source = "permType")
    @Mapping(target = "module", source = "moduleCode")
    @Mapping(target = "requiresApproval", source = "requiresApproval", qualifiedByName = "flag")
    PermissionResponse toResponse(AuthPermission permission);

    List<PermissionResponse> toResponses(List<AuthPermission> permissions);

    @Mapping(target = "code", source = "permissionCode")
    @Mapping(target = "name", source = "permissionName")
    PageResponse toPage(AuthPermission permission);

    List<PageResponse> toPages(List<AuthPermission> permissions);

    /**
     * 新建权限点。类型相关的取值（类型、页面标识、模块、动作、风险级别）已由调用方按业务规则归一。
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "permissionCode", source = "code")
    @Mapping(target = "permissionName", source = "request.name")
    @Mapping(target = "permType", source = "type")
    @Mapping(target = "pageKey", source = "pageKey")
    @Mapping(target = "moduleCode", source = "module")
    @Mapping(target = "actionCode", source = "action")
    @Mapping(target = "riskLevel", source = "riskLevel")
    @Mapping(target = "requiresApproval", source = "request.requiresApproval", qualifiedByName = "flagValue")
    @Mapping(target = "sortOrder", source = "request.sortOrder", defaultValue = "0")
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    @Mapping(target = "version", constant = "0")
    @Mapping(target = "deleted", constant = "0")
    AuthPermission toNewPermission(PermissionSaveRequest request, String code, String type, String pageKey,
                                   String module, String action, String riskLevel, LocalDateTime now);

    /** 编辑：权限编码与审计字段不在此处覆盖；未填写的字段保持原值 */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "permissionCode", ignore = true)
    @Mapping(target = "permissionName", source = "request.name")
    @Mapping(target = "permType", source = "type")
    @Mapping(target = "pageKey", source = "pageKey")
    @Mapping(target = "moduleCode", source = "module")
    @Mapping(target = "actionCode", source = "action")
    @Mapping(target = "riskLevel", source = "riskLevel")
    @Mapping(target = "requiresApproval", source = "request.requiresApproval", qualifiedByName = "flagValue")
    @Mapping(target = "sortOrder", source = "request.sortOrder", defaultValue = "0")
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", source = "now")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updatePermission(PermissionSaveRequest request, String type, String pageKey, String module,
                          String action, String riskLevel, LocalDateTime now,
                          @MappingTarget AuthPermission target);

    @Named("flag")
    default boolean toFlag(Integer value) {
        return value != null && value == 1;
    }

    @Named("flagValue")
    default Integer toFlagValue(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }
}
