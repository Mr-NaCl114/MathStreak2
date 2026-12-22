package com.lods.authentication.infrastructure.model.user;

import com.lods.authentication.infrastructure.model.user.UserPermissionRecord;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 覆盖用户级授权的仓储条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionReplaceCriteria {

    private Long userId;
    private List<UserPermissionRecord> items;
}
