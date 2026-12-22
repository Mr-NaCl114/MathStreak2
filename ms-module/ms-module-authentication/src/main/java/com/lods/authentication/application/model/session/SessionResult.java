package com.lods.authentication.application.model.session;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

import java.util.Set;

/** 已校验会话的应用层快照。 */
@Data
public class SessionResult {

    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
}
