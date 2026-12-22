package com.lods.authentication.application.model.auth;

import com.lods.authentication.domain.model.user.UserStatus;
import lombok.Data;

/** 应用用例需要的用户快照。 */
@Data
public class UserSnapshot {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private UserStatus status;
    private Integer permissionVersion;
}
