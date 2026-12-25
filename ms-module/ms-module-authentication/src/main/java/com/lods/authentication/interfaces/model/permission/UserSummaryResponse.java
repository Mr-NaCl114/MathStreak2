package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;

@Data
public class UserSummaryResponse {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
}
