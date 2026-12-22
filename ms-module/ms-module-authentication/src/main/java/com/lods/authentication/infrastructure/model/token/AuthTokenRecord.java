package com.lods.authentication.infrastructure.model.token;

import com.lods.authentication.domain.model.token.ClientType;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import lombok.Data;

import java.time.LocalDateTime;

/** 令牌仓储输入输出记录。 */
@Data
public class AuthTokenRecord {

    private Long id;
    private TokenType tokenType;
    private String jti;
    private String tokenHash;
    private SubjectType subjectType;
    private Long subjectId;
    private String roleCode;
    private Integer permissionVersion;
    private String familyId;
    private Long parentId;
    private Long replacedById;
    private String channel;
    private ClientType clientType;
    private String ip;
    private String userAgent;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime lastActiveAt;
    private LocalDateTime usedAt;
    private LocalDateTime revokedAt;
    private RevokeReason revokeReason;
    private TokenStatus status;
}
