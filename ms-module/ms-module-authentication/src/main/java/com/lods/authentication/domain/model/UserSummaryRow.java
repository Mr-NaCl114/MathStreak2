package com.lods.authentication.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

/** 人员管理列表的读模型 */
@Data
public class UserSummaryRow {

    private Long id;
    private String username;
    private String nickname;
    private String roleCode;
    private String roleName;
    private String status;
    private LocalDateTime lastLoginAt;
}
