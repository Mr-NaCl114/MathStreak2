package com.lods.authentication.infrastructure.security;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.interfaces.security.RequirePermission;
import com.lods.authentication.interfaces.model.auth.WebActor;
import com.lods.authentication.interfaces.security.WebAuthContext;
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

        WebActor actor = WebAuthContext.get();
        if (actor == null) {
            throw new BizException(AuthErrorCode.AUTH_UNAUTHENTICATED);
        }

        Set<String> owned = actor.getPermissions();
        boolean allowed = required.all()
                ? owned.containsAll(Arrays.asList(required.value()))
                : Arrays.stream(required.value()).anyMatch(owned::contains);

        if (!allowed) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_DENIED,
                    String.join(",", required.value()));
        }
        return true;
    }
}
