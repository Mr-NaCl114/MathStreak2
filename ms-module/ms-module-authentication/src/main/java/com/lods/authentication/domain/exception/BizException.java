package com.lods.authentication.domain.exception;

import com.lods.types.error.ProjectErrorCode;
import com.lods.types.error.ProjectException;

/**
 * Authentication 模块业务异常，只接受受控错误枚举。
 * 核心跳转：{@link AuthErrorCode} -> {@link ProjectException} -> 接口错误响应。
 */
public class BizException extends ProjectException {

    public BizException(ProjectErrorCode errorCode, Object... arguments) {
        super(errorCode, arguments);
    }
}
