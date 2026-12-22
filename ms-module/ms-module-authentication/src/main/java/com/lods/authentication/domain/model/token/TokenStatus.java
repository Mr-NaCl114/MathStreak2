package com.lods.authentication.domain.model.token;

/** 令牌生命周期状态。 */
public enum TokenStatus {
    ACTIVE,
    USED,
    REVOKED,
    EXPIRED
}
