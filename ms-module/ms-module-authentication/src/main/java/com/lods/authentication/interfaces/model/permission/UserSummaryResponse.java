package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserSummaryResponse {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
}
