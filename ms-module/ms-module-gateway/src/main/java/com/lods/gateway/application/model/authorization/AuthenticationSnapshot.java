package com.lods.gateway.application.model.authorization;

import com.lods.gateway.model.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 认证内省返回的应用层主体快照。
 * 核心跳转：认证内省端口 -> {@link AiAuthorizationApplicationService}。
 */
@Getter
@AllArgsConstructor
public class AuthenticationSnapshot {

    private final Long subjectId;
    private final SubjectType subjectType;
    private final String roleCode;
    private final Integer permissionVersion;
    private final Set<String> permissions;
}
