package com.lods.authentication.interfaces.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserPermissionResponse {

    private String permissionCode;
    private String effect;
    private String scopeType;
    private String scopeValue;
    private LocalDateTime expireAt;
}
