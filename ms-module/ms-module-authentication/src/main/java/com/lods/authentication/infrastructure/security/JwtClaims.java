package com.lods.authentication.infrastructure.security;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class JwtClaims {

    private Long subjectId;
    private String subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private Instant expiresAt;
}
