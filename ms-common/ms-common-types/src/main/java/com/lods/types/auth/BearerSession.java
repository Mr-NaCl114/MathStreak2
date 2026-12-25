package com.lods.types.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * 网关与认证模块共享的 Bearer 会话快照。
 * 核心跳转：认证令牌缓存 -> {@link BearerSession} -> 网关可信身份上下文。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BearerSession {

    private Long subjectId;
    private String subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
    private Long expiresAtEpochSecond;
    private String tokenHash;
}
