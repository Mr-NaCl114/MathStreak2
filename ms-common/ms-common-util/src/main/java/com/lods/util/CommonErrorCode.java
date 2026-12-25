package com.lods.util;

import com.lods.types.error.ProjectErrorCode;

/**
 * Common 工具模块统一错误信息。
 * 核心跳转：Common 工具 -> {@link com.lods.types.error.ProjectException}。
 */
public enum CommonErrorCode implements ProjectErrorCode {
    COMMON_DIGEST_UNAVAILABLE("COMMON_DIGEST_UNAVAILABLE", "摘要算法不可用", 500),
    COMMON_SNOWFLAKE_WORKER_INVALID(
            "COMMON_SNOWFLAKE_WORKER_INVALID",
            "雪花 ID worker 必须在 0 到 1023 之间",
            500),
    COMMON_SNOWFLAKE_CLOCK_ROLLBACK(
            "COMMON_SNOWFLAKE_CLOCK_ROLLBACK",
            "系统时钟发生回拨，无法生成雪花 ID",
            500),
    COMMON_SNOWFLAKE_EPOCH_INVALID(
            "COMMON_SNOWFLAKE_EPOCH_INVALID",
            "系统时间早于雪花 ID 起始时间",
            500),
    COMMON_SNOWFLAKE_TIMESTAMP_EXHAUSTED(
            "COMMON_SNOWFLAKE_TIMESTAMP_EXHAUSTED",
            "雪花 ID 时间位已耗尽",
            500);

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
