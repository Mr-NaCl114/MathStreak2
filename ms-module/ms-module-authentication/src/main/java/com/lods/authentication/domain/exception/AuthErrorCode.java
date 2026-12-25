package com.lods.authentication.domain.exception;

import com.lods.types.error.ProjectErrorCode;
import lombok.RequiredArgsConstructor;

/**
 * Authentication 模块受控错误码。
 * 核心跳转：业务代码 -> {@link BizException} -> GlobalExceptionHandler。
 */
@RequiredArgsConstructor
public enum AuthErrorCode implements ProjectErrorCode {

    AUTH_LOGIN_LOCKED("登录失败次数过多，请稍后再试", 423),
    AUTH_BAD_CREDENTIALS("用户名或密码错误", 401),
    AUTH_REFRESH_TOKEN_REQUIRED("缺少刷新令牌", 401),
    AUTH_REFRESH_TOKEN_INVALID("刷新令牌无效或已失效", 401),
    AUTH_REFRESH_TOKEN_EXPIRED("刷新令牌已过期", 401),
    AUTH_ACCESS_TOKEN_REQUIRED("缺少访问令牌", 401),
    AUTH_SESSION_INVALID("会话无效或已失效", 401),
    AUTH_SESSION_EXPIRED("会话已过期", 401),
    AUTH_SESSION_CACHE_UNAVAILABLE("会话缓存不可用", 503),
    AUTH_ACCOUNT_UNAVAILABLE("账户不可用", 401),
    AUTH_GUEST_INVALID("游客身份无效或已过期", 401),
    AUTH_UNAUTHENTICATED("未认证", 401),
    AUTH_PERMISSION_DENIED("缺少访问权限：%s", 403),
    AUTH_INTERNAL_UNAUTHORIZED("内部调用未授权", 401),
    AUTH_USER_NOT_FOUND("用户不存在", 404),
    AUTH_ROLE_NOT_FOUND("角色不存在：%s", 404),
    AUTH_PERMISSION_NOT_FOUND("权限点不存在：%s", 404),
    AUTH_PERMISSION_CODES_INVALID("包含不存在的权限编码", 400),
    AUTH_ROLE_CODE_REQUIRED("角色编码不能为空", 400),
    AUTH_PERMISSION_CODE_REQUIRED("权限编码不能为空", 400),
    AUTH_CODE_LIST_REQUIRED("编码列表不能为空", 400),
    AUTH_ROLE_CODE_EXISTS("角色编码已存在：%s", 409),
    AUTH_PERMISSION_CODE_EXISTS("权限编码已存在：%s", 409),
    AUTH_ROLE_BUILT_IN_PROTECTED("内置角色不可删除：%s", 409),
    AUTH_ROLE_IN_USE("以下角色仍有用户，请先转移后再删除：%s", 409),
    AUTH_PAGE_KEY_EXISTS("页面标识已被占用：%s", 409),
    AUTH_PERMISSION_POINT_IN_USE("以下权限点仍被角色授权，请先解除授权：%s", 409),
    AUTH_PERMISSION_TYPE_REQUIRED("权限类型不能为空", 400),
    AUTH_PAGE_KEY_REQUIRED("页面类型的权限点必须填写页面标识", 400),
    AUTH_API_SCOPE_REQUIRED("接口类型的权限点必须填写所属模块与动作", 400),
    AUTH_SELF_ROLE_CHANGE("不能修改自己的角色", 409),
    AUTH_SELF_PERMISSION_CHANGE("不能修改自己的权限覆盖", 409),
    AUTH_ROLE_LEVEL_REQUIRED("自建角色必须指定角色等级", 400),
    AUTH_ROLE_LEVEL_FORBIDDEN("不能授予不低于自身的角色", 403),
    AUTH_ROLE_LEVEL_TOO_HIGH("角色等级必须低于当前身份等级 %d", 403),
    AUTH_LAST_SYSTEM_ADMIN("必须保留至少一个系统管理员账户", 409),
    AUTH_GRANT_EFFECT_REQUIRED("权限效果不能为空", 400),
    AUTH_PASSWORD_PROCESS_FAILED("口令处理失败", 500),
    AUTH_PARAMETER_INVALID("请求参数不合法", 400),
    AUTH_PARAMETER_VALIDATION_FAILED("参数校验失败：%s", 400),
    AUTH_PARAMETER_TYPE_INVALID("请求参数类型不正确", 400),
    AUTH_PARAMETER_MISSING("缺少必要请求参数", 400),
    AUTH_REQUEST_BODY_INVALID("请求体格式不正确", 400),
    AUTH_MEDIA_TYPE_UNSUPPORTED("不支持的请求内容类型", 415),
    AUTH_METHOD_NOT_ALLOWED("不支持的请求方法", 405),
    AUTH_ENDPOINT_NOT_FOUND("请求资源不存在", 404),
    AUTH_INTERNAL_ERROR("认证服务内部异常", 500);

    private final String message;
    private final int httpStatus;

    @Override
    public String code() {
        return name();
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
