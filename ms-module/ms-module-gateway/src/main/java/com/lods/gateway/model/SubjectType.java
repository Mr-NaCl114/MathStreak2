package com.lods.gateway.model;

/**
 * 认证主体类型。
 * 核心跳转：Authentication introspection -> Gateway 身份上下文。
 */
public enum SubjectType {
    USER,
    GUEST;

    public static SubjectType fromCode(String value) {
        return valueOf(value == null ? "" : value.trim().toUpperCase(java.util.Locale.ROOT));
    }
}
