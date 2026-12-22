package com.lods.gateway.interfaces.model.authorization;

import com.lods.gateway.model.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 写给下游服务的接口层可信身份。
 * 核心跳转：应用鉴权结果 -> {@link AiAuthorizationFilter}。
 */
@Getter
@AllArgsConstructor
public class TrustedIdentity {

    private final Long subjectId;
    private final SubjectType subjectType;
    private final String roleCode;
    private final Integer permissionVersion;
}
