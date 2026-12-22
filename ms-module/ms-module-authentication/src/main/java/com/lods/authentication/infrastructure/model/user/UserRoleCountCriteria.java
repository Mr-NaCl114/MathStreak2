package com.lods.authentication.infrastructure.model.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 按角色统计用户的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleCountCriteria {

    private String roleCode;
    private Long excludeUserId;
}
