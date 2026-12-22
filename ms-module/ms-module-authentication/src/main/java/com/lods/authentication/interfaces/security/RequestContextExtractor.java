package com.lods.authentication.interfaces.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Servlet 请求上下文的接口层提取器。
 */
public final class RequestContextExtractor {

    private static final String FORWARDED_FOR = "X-Forwarded-For";
    private static final String USER_AGENT = "User-Agent";

    private RequestContextExtractor() {
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader(FORWARDED_FOR);
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public static String userAgent(HttpServletRequest request) {
        return request.getHeader(USER_AGENT);
    }
}
