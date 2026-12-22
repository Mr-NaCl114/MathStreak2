package com.lods.authentication.domain.model.session;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

import java.util.Set;

/** 已完成主体状态与权限版本校验的会话快照。 */
@Data
public class VerifiedSession {

    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
}
