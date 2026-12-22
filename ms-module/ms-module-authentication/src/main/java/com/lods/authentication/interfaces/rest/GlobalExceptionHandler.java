package com.lods.authentication.interfaces.rest;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.types.error.ProjectErrorCode;
import com.lods.types.error.ProjectException;
import com.lods.types.response.BaseResponse;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Authentication HTTP 异常出口，全部业务错误统一转换为受控响应。
 * 核心跳转：Controller/Filter -> {@link GlobalExceptionHandler} -> BaseResponse。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ProjectException.class)
    public ResponseEntity<BaseResponse> handleProjectException(ProjectException exception) {
        return response(exception.getErrorCode(), exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception) {
        return response(AuthErrorCode.AUTH_PARAMETER_VALIDATION_FAILED,
                validationMessage(exception.getBindingResult()));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<BaseResponse> handleBind(BindException exception) {
        return response(AuthErrorCode.AUTH_PARAMETER_VALIDATION_FAILED,
                validationMessage(exception.getBindingResult()));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<BaseResponse> handleHandlerMethodValidation() {
        return response(AuthErrorCode.AUTH_PARAMETER_INVALID);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<BaseResponse> handleConstraintViolation(
            ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getMessage())
                .filter(value -> !value.isBlank())
                .orElse(AuthErrorCode.AUTH_PARAMETER_INVALID.message());
        return response(AuthErrorCode.AUTH_PARAMETER_VALIDATION_FAILED, message);
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class,
            MissingRequestCookieException.class
    })
    public ResponseEntity<BaseResponse> handleMissingParameter() {
        return response(AuthErrorCode.AUTH_PARAMETER_MISSING);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<BaseResponse> handleTypeMismatch() {
        return response(AuthErrorCode.AUTH_PARAMETER_TYPE_INVALID);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<BaseResponse> handleUnreadableBody() {
        return response(AuthErrorCode.AUTH_REQUEST_BODY_INVALID);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<BaseResponse> handleUnsupportedMediaType() {
        return response(AuthErrorCode.AUTH_MEDIA_TYPE_UNSUPPORTED);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<BaseResponse> handleMethodNotSupported() {
        return response(AuthErrorCode.AUTH_METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<BaseResponse> handleNotFound() {
        return response(AuthErrorCode.AUTH_ENDPOINT_NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse> handleOther(Exception exception) {
        log.error("Authentication 未处理异常", exception);
        return response(AuthErrorCode.AUTH_INTERNAL_ERROR);
    }

    private static String validationMessage(BindingResult bindingResult) {
        String message = bindingResult.getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .filter(value -> value != null && !value.isBlank())
                .orElse(AuthErrorCode.AUTH_PARAMETER_INVALID.message());
        return AuthErrorCode.AUTH_PARAMETER_VALIDATION_FAILED.format(message);
    }

    private static ResponseEntity<BaseResponse> response(ProjectErrorCode errorCode) {
        return response(errorCode, errorCode.message());
    }

    private static ResponseEntity<BaseResponse> response(ProjectErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.httpStatus())
                .body(BaseResponse.failure(errorCode, message, ""));
    }
}
