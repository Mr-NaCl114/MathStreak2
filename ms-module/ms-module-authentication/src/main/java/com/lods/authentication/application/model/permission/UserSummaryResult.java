package com.lods.authentication.application.model.permission;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 人员列表结果。 */
@Data
public class UserSummaryResult {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
}
