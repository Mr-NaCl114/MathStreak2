package com.lods.types.error;

/**
 * 项目统一错误信息契约。
 * 核心跳转：模块错误枚举 -> {@link ProjectException} -> BaseResponse。
 */
public interface ProjectErrorCode {

    String code();

    String message();

    int httpStatus();

    default String format(Object... arguments) {
        return arguments == null || arguments.length == 0 ? message() : message().formatted(arguments);
    }
}
