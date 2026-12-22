package com.lods.authentication.infrastructure.model.token;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 原子消费刷新令牌的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenMarkUsedCriteria {

    private Long id;
    private LocalDateTime usedAt;
}
