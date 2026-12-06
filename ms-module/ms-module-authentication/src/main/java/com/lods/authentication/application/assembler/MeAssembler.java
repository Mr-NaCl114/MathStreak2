package com.lods.authentication.application.assembler;

import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.interfaces.dto.MeResponse;
import com.lods.authentication.interfaces.dto.PageResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * 当前身份响应的组装。
 */
@Mapper(componentModel = "spring")
public interface MeAssembler {

    @Mapping(target = "id", source = "principal.subjectId")
    @Mapping(target = "nickname", source = "principal.displayName")
    @Mapping(target = "roleCode", source = "principal.roleCode")
    @Mapping(target = "roleName", source = "roleName")
    @Mapping(target = "roleLevel", source = "roleLevel")
    @Mapping(target = "pages", source = "pages")
    /* 必须显式指定：principal 上也有 permissions，不指定会被自动映射成全量生效权限 */
    @Mapping(target = "permissions", source = "apiPermissions")
    @Mapping(target = "permissionVersion", source = "principal.permissionVersion")
    @Mapping(target = "guest", source = "guest")
    MeResponse toMe(AuthPrincipal principal, String roleName, int roleLevel, List<PageResponse> pages,
                    List<String> apiPermissions, boolean guest);
}
