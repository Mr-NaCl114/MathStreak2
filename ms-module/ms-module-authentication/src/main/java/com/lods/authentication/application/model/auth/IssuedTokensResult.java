package com.lods.authentication.application.model.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;

/** 令牌签发结果：refresh 仅供接口层写 Cookie。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IssuedTokensResult {

    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private Long refreshTokenId;
    private Duration refreshTtl;
}
