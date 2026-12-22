package com.lods.authentication.application.model.auth;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

/** 已持久化令牌的应用层结果。 */
@Data
public class TokenResult {

    private Long id;
    private String jti;
    private SubjectType subjectType;
    private Long subjectId;
    private String familyId;
}
