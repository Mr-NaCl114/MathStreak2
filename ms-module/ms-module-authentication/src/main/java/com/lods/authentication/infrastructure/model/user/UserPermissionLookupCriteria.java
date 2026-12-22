package com.lods.authentication.infrastructure.model.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 查询用户有效授权的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionLookupCriteria {

    private Long userId;
    private LocalDateTime now;
}
