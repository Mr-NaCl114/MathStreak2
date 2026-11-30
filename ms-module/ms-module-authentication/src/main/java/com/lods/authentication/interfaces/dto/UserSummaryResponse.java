package com.lods.authentication.interfaces.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserSummaryResponse {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private String status;
    private LocalDateTime lastLoginAt;
}
