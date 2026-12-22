package com.lods.authentication.interfaces.security;

import com.lods.authentication.interfaces.model.auth.WebActor;

/**
 * 当前 Web 请求的认证上下文，只存在于接口适配边界。
 */
public final class WebAuthContext {

    public static final String ATTRIBUTE = "ms.auth.webActor";

    private static final ThreadLocal<WebActor> HOLDER = new ThreadLocal<>();

    private WebAuthContext() {
    }

    public static void set(WebActor actor) {
        HOLDER.set(actor);
    }

    public static WebActor get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
