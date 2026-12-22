package com.lods.gateway.application.model.authorization;

import com.lods.gateway.model.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用层可信身份结果。
 * 核心跳转：领域授权结果 -> {@link AiAuthorizationResult}。
 */
@Getter
@AllArgsConstructor
public class AiAuthorizationIdentity {

    private final Long subjectId;
    private final SubjectType subjectType;
    private final String roleCode;
    private final Integer permissionVersion;
}
