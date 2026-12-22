package com.lods.authentication.infrastructure.model.token;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.token.ClientType;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import lombok.Data;

import java.time.LocalDateTime;

/** 令牌表持久化行；仅用于 MyBatis 读写。 */
@Data
@TableName("ms_auth_token")
public class AuthTokenRow {

    @TableId(type = IdType.ASSIGN_ID)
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
