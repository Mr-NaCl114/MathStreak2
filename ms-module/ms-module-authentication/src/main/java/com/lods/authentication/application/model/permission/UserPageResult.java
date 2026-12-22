package com.lods.authentication.application.model.permission;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 人员分页结果。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPageResult {

    private List<UserSummaryResult> items;
    private long total;
}
