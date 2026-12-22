package com.lods.util;

import com.lods.types.error.ProjectErrorCode;

/**
 * Common 工具模块统一错误信息。
 * 核心跳转：Common 工具 -> {@link com.lods.types.error.ProjectException}。
 */
public enum CommonErrorCode implements ProjectErrorCode {
    COMMON_DIGEST_UNAVAILABLE("COMMON_DIGEST_UNAVAILABLE", "摘要算法不可用", 500);

    private final String code;
    private final String message;
    private final int httpStatus;

    CommonErrorCode(String code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public String message() {
        return message;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
