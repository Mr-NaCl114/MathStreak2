package com.lods.gateway.domain.model.authorization;

import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.model.SubjectType;
import com.lods.types.error.ProjectException;
import lombok.Getter;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 网关鉴权使用的认证主体快照。
 * 核心跳转：应用层认证快照 -> {@link com.lods.gateway.domain.service.AiPermissionPolicy}。
 */
@Getter
public class AuthenticatedPrincipal {
    private final Long subjectId;
    private final SubjectType subjectType;
    private final String roleCode;
    private final Integer permissionVersion;
    private final Set<String> permissions;

    public AuthenticatedPrincipal(
            Long subjectId,
            SubjectType subjectType,
            String roleCode,
            Integer permissionVersion,
            Set<String> permissions) {
        if (subjectId == null
                || subjectType == null
                || roleCode == null || roleCode.isBlank()
                || permissionVersion == null
                || permissions == null) {
            throw new ProjectException(GatewayErrorCode.GATEWAY_AUTH_SNAPSHOT_INVALID);
        }
        this.subjectId = subjectId;
        this.subjectType = subjectType;
        this.roleCode = roleCode;
        this.permissionVersion = permissionVersion;
        this.permissions = Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
    }

}
