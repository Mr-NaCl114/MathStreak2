package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.AuthRole;
import com.lods.authentication.interfaces.dto.RoleResponse;
import com.lods.authentication.interfaces.dto.RoleSaveRequest;
import org.mapstruct.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色在各层之间的对象转换。
 */
@Mapper(componentModel = "spring")
public interface RoleAssembler {

    @Mapping(target = "builtIn", source = "builtIn", qualifiedByName = "flag")
    RoleResponse toResponse(AuthRole role);

    List<RoleResponse> toResponses(List<AuthRole> roles);

    /** 新建自建角色：编码、等级与审计字段由调用方给出 */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roleCode", source = "roleCode")
    @Mapping(target = "roleLevel", source = "roleLevel")
    @Mapping(target = "parentRoleCode", ignore = true)
    @Mapping(target = "builtIn", constant = "0")
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    @Mapping(target = "version", constant = "0")
    @Mapping(target = "deleted", constant = "0")
    AuthRole toNewRole(RoleSaveRequest request, String roleCode, int roleLevel, LocalDateTime now);

    /** 编辑：编码、等级与审计字段不在此处覆盖，等级是否可改由调用方判断；未填写的字段保持原值 */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roleCode", ignore = true)
    @Mapping(target = "roleLevel", ignore = true)
    @Mapping(target = "parentRoleCode", ignore = true)
    @Mapping(target = "builtIn", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateRole(RoleSaveRequest request, @MappingTarget AuthRole role);

    @Named("flag")
    default boolean toFlag(Integer value) {
        return value != null && value == 1;
    }
}
