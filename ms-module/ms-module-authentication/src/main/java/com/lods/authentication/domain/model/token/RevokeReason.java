package com.lods.authentication.domain.model.token;

/** 令牌撤销原因。 */
public enum RevokeReason {
    LOGOUT,
    ROLE_CHANGED,
    REUSE_DETECTED
}
