package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 撤销主体刷新令牌的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenRevokeSubjectCriteria {

    private SubjectType subjectType;
    private Long subjectId;
    private RevokeReason reason;
    private LocalDateTime revokedAt;
}
