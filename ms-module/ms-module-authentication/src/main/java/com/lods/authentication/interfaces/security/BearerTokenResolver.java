package com.lods.authentication.interfaces.security;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import org.springframework.util.StringUtils;

/**
 * 统一解析 Bearer 请求头。
 * 核心跳转：AuthenticationFilter/InternalAuthController -> {@link BearerTokenResolver}。
 */
public final class BearerTokenResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    private BearerTokenResolver() {
    }

    public static String resolve(String authorization) {
        if (!StringUtils.hasText(authorization)
                || authorization.length() <= BEARER_PREFIX.length()
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw new BizException(AuthErrorCode.AUTH_ACCESS_TOKEN_REQUIRED);
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (!StringUtils.hasText(token)) {
            throw new BizException(AuthErrorCode.AUTH_ACCESS_TOKEN_REQUIRED);
        }
        return token;
    }
}
