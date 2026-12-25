package com.lods.gateway.error;

import com.lods.types.error.ProjectErrorCode;

/**
 * Gateway 模块统一错误信息。
 * 核心跳转：过滤器校验与 Redis 访问失败 -> {@link ProjectErrorCode} -> BaseResponse。
 */
public enum GatewayErrorCode implements ProjectErrorCode {

    GATEWAY_ACCESS_TOKEN_MISSING(
            "GATEWAY_ACCESS_TOKEN_MISSING", "缺少或无法解析访问令牌", 401),
    GATEWAY_ACCESS_TOKEN_INVALID(
            "GATEWAY_ACCESS_TOKEN_INVALID", "访问令牌无效或已过期", 401),
    GATEWAY_IDEMPOTENCY_KEY_INVALID(
            "GATEWAY_IDEMPOTENCY_KEY_INVALID", "缺少或非法的 Idempotency-Key", 400),
    GATEWAY_IDEMPOTENCY_CONFLICT(
            "GATEWAY_IDEMPOTENCY_CONFLICT", "重复的幂等请求", 409),
    GATEWAY_SSE_CURSOR_INVALID(
            "GATEWAY_SSE_CURSOR_INVALID", "SSE 事件游标不合法", 400),
    GATEWAY_REDIS_UNAVAILABLE(
            "GATEWAY_REDIS_UNAVAILABLE", "网关 Redis 服务暂不可用", 503),
    GATEWAY_DOWNSTREAM_UNAVAILABLE(
            "GATEWAY_DOWNSTREAM_UNAVAILABLE", "下游服务暂不可用", 503),
    GATEWAY_RESPONSE_COMMITTED(
            "GATEWAY_RESPONSE_COMMITTED", "响应已提交，无法写入统一错误体", 500);

    private final String code;
    private final String message;
    private final int httpStatus;

    GatewayErrorCode(String code, String message, int httpStatus) {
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
