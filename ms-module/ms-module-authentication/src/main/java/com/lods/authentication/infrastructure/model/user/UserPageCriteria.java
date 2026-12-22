package com.lods.authentication.infrastructure.model.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 人员列表分页条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPageCriteria {

    private String keyword;
    private int offset;
    private int limit;
}
