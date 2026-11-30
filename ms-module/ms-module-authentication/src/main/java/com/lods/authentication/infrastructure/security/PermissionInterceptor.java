package com.lods.authentication.infrastructure.security;

import com.lods.authentication.domain.exception.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;

@Component
public class PermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }

        RequirePermission required = method.getMethodAnnotation(RequirePermission.class);
        if (required == null) {
            required = method.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (required == null) {
            return true;
        }

        AuthPrincipal principal = AuthContext.get();
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }

        Set<String> owned = principal.getPermissions();
        boolean allowed = required.all()
                ? owned.containsAll(Arrays.asList(required.value()))
                : Arrays.stream(required.value()).anyMatch(owned::contains);

        if (!allowed) {
            throw BizException.forbidden("缺少权限: " + String.join(",", required.value()));
        }
        return true;
    }
}
