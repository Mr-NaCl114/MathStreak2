package com.lods.authentication.infrastructure.model.token;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 记录刷新令牌后继者的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenReplaceCriteria {

    private Long id;
    private Long replacedById;
}
