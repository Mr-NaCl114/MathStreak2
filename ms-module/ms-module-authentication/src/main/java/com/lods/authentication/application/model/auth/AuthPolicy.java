package com.lods.authentication.application.model.auth;

import lombok.Data;

import java.time.Duration;

/** Authentication 应用层运行策略，不包含任何基础设施配置类型。 */
@Data
public class AuthPolicy {

    private Duration accessTokenTtl;
    private Duration refreshTokenTtl;
    private Duration guestTokenTtl;
    private Duration wsTicketTtl;
    private Integer maxLoginFailures;
    private Duration loginLockDuration;
    private Duration permissionCacheTtl;
    private Boolean refreshCookieSecure;
}
