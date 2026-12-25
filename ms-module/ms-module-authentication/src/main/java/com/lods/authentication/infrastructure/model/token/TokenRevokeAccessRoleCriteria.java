package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.RevokeReason;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 角色权限变化时撤销该角色访问令牌的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenRevokeAccessRoleCriteria {

    private String roleCode;
    private RevokeReason reason;
    private LocalDateTime revokedAt;
}
