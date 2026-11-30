package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ACCESS / REFRESH / WS_TICKET 三类令牌共用一张表。
 */
@Data
@TableName("ms_auth_token")
public class AuthToken {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String tokenType;
    private String jti;
    private String tokenHash;
    private String subjectType;
    private Long subjectId;
    private String roleCode;
    private Integer permissionVersion;
    private String familyId;
    private Long parentId;
    private Long replacedById;
    private String channel;
    private String clientType;
    private String ip;
    private String userAgent;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime lastActiveAt;
    private LocalDateTime usedAt;
    private LocalDateTime revokedAt;
    private String revokeReason;
    private String status;
}
