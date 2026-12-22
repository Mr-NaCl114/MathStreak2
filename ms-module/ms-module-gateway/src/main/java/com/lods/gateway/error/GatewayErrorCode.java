package com.lods.gateway.error;

import com.lods.types.error.ProjectErrorCode;

/**
 * Gateway 模块统一错误信息。
 * 核心跳转：接口、应用、领域与基础设施异常 -> {@link com.lods.types.error.ProjectException}。
 */
public enum GatewayErrorCode implements ProjectErrorCode {

    GATEWAY_ACCESS_TOKEN_MISSING(
            "GATEWAY_ACCESS_TOKEN_MISSING", "缺少或无法解析访问令牌", 401),
    GATEWAY_ACCESS_TOKEN_INVALID(
            "GATEWAY_ACCESS_TOKEN_INVALID", "访问令牌无效或已过期", 401),
    GATEWAY_AI_PERMISSION_DENIED(
            "GATEWAY_AI_PERMISSION_DENIED", "缺少访问所需权限", 403),
    GATEWAY_AUTH_FORBIDDEN(
            "GATEWAY_AUTH_FORBIDDEN", "认证服务拒绝内部调用", 403),
    GATEWAY_AUTH_UNAVAILABLE(
            "GATEWAY_AUTH_UNAVAILABLE", "认证服务暂不可用", 503),
    GATEWAY_AUTH_RESPONSE_INVALID(
            "GATEWAY_AUTH_RESPONSE_INVALID", "认证服务返回无效响应", 503),
    GATEWAY_AUTH_SNAPSHOT_INVALID(
            "GATEWAY_AUTH_SNAPSHOT_INVALID", "认证快照字段不完整", 503),
    GATEWAY_AI_ROUTE_INVALID(
            "GATEWAY_AI_ROUTE_INVALID", "请求不是 AI 路由", 500),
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
