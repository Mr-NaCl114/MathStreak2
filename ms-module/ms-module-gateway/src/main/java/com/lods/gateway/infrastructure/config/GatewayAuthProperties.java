package com.lods.gateway.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;

/**
 * Gateway 内部认证调用配置。
 * 核心跳转：{@link com.lods.gateway.infrastructure.config.AuthIntrospectionConfiguration}
 * -> {@link com.lods.gateway.infrastructure.client.AuthIntrospectionClient}。
 */
@ConfigurationProperties(prefix = "ms.gateway.auth")
public record GatewayAuthProperties(
        String introspectUrl,
        Duration introspectTimeout,
        List<String> whitelist
) {

    public GatewayAuthProperties {
        introspectUrl = StringUtils.hasText(introspectUrl)
                ? introspectUrl
                : "lb://ms-module-authentication/internal/auth/introspect";
        introspectTimeout = introspectTimeout == null || introspectTimeout.isNegative()
                || introspectTimeout.isZero()
                ? Duration.ofSeconds(3)
                : introspectTimeout;
        whitelist = whitelist == null ? List.of() : List.copyOf(whitelist);
    }
}
