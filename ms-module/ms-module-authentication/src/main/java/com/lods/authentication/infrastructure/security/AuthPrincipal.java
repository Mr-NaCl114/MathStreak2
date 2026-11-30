package com.lods.authentication.infrastructure.security;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Set;

@Data
@AllArgsConstructor
public class AuthPrincipal {

    private Long subjectId;
    private String subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
}
