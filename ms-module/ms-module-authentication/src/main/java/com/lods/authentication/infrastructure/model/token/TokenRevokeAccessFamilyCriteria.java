package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.RevokeReason;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 刷新轮换时撤销同家族旧访问令牌的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenRevokeAccessFamilyCriteria {

    private String familyId;
    private RevokeReason reason;
    private LocalDateTime revokedAt;
}
