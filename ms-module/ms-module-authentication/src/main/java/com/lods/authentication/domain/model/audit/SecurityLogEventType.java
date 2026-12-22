package com.lods.authentication.domain.model.audit;

/** Authentication 安全事件类型。 */
public enum SecurityLogEventType {
    LOGIN_SUCCESS,
    LOGIN_FAIL,
    LOGOUT,
    ROLE_CREATED,
    ROLE_UPDATED,
    ROLE_DELETED,
    ROLE_CHANGED,
    PERMISSION_CHANGED,
    PERMISSION_POINT_CREATED,
    PERMISSION_POINT_UPDATED,
    PERMISSION_POINT_DELETED,
    TOKEN_REVOKED
}
