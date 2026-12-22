package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.TokenType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 按摘要与类型查询令牌。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenLookupCriteria {

    private String tokenHash;
    private TokenType tokenType;
}
