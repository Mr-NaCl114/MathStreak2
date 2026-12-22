package com.lods.authentication.domain.model.user;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 人员管理列表的领域读模型。 */
@Data
public class UserSummary {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
}
