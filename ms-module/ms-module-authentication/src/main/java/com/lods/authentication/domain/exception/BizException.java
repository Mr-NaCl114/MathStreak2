package com.lods.authentication.domain.exception;

import lombok.Getter;

@Getter
public class BizException extends RuntimeException {

    private final String code;
    private final int httpStatus;

    public BizException(String code, String message, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public static BizException unauthorized(String message) {
        return new BizException("401", message, 401);
    }

    public static BizException forbidden(String message) {
        return new BizException("403", message, 403);
    }

    public static BizException badRequest(String message) {
        return new BizException("400", message, 400);
    }

    public static BizException conflict(String message) {
        return new BizException("409", message, 409);
    }
}
