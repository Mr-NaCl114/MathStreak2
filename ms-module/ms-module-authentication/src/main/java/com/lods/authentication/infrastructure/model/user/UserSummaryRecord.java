package com.lods.authentication.infrastructure.model.user;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 人员管理列表仓储输出记录。 */
@Data
public class UserSummaryRecord {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
}
