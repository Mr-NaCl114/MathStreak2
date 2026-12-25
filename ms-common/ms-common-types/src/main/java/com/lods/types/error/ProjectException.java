package com.lods.types.error;

import lombok.Getter;

/**
 * 项目统一业务异常，只接受受控错误枚举。
 * 核心跳转：模块业务代码 -> {@link ProjectErrorCode} -> ProjectException。
 */
@Getter
public class ProjectException extends RuntimeException {

    private final ProjectErrorCode errorCode;

    public ProjectException(ProjectErrorCode errorCode, Object... arguments) {
        super(errorCode.format(arguments));
        this.errorCode = errorCode;
    }

    public ProjectException(ProjectErrorCode errorCode, Throwable cause, Object... arguments) {
        super(errorCode.format(arguments), cause);
        this.errorCode = errorCode;
    }

    public static ProjectException of(ProjectErrorCode errorCode, Object... arguments) {
        return new ProjectException(errorCode, arguments);
    }

    public static ProjectException of(
            ProjectErrorCode errorCode,
            Throwable cause,
            Object... arguments) {
        return new ProjectException(errorCode, cause, arguments);
    }

    public String getCode() {
        return errorCode.code();
    }

    public int getHttpStatus() {
        return errorCode.httpStatus();
    }
}
