package com.lods.authentication.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Authentication 运行参数，仅包含 TTL、锁定与 Cookie 等非敏感配置。
 */
@ConfigurationProperties(prefix = "ms.auth")
public record AuthProperties(
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        Duration guestTokenTtl,
        Duration wsTicketTtl,
        Integer maxLoginFailures,
        Duration loginLockDuration,
        Duration permissionCacheTtl,
        Boolean refreshCookieSecure
) {

    public AuthProperties {
        accessTokenTtl = accessTokenTtl == null ? Duration.ofMinutes(30) : accessTokenTtl;
        refreshTokenTtl = refreshTokenTtl == null ? Duration.ofDays(14) : refreshTokenTtl;
        guestTokenTtl = guestTokenTtl == null ? Duration.ofDays(7) : guestTokenTtl;
        wsTicketTtl = wsTicketTtl == null ? Duration.ofSeconds(45) : wsTicketTtl;
        maxLoginFailures = maxLoginFailures == null || maxLoginFailures < 1 ? 5 : maxLoginFailures;
        loginLockDuration = loginLockDuration == null ? Duration.ofMinutes(15) : loginLockDuration;
        permissionCacheTtl = permissionCacheTtl == null ? Duration.ofMinutes(5) : permissionCacheTtl;
        refreshCookieSecure = refreshCookieSecure != null && refreshCookieSecure;
    }

}
