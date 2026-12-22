package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.RevokeReason;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 撤销刷新令牌家族的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenRevokeFamilyCriteria {

    private String familyId;
    private RevokeReason reason;
    private LocalDateTime revokedAt;
}
