package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.AuthApplicationService;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.infrastructure.config.AuthProperties;
import com.lods.authentication.infrastructure.security.AuthContext;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.interfaces.dto.LoginRequest;
import com.lods.authentication.interfaces.dto.TokenResponse;
import com.lods.authentication.interfaces.dto.WsTicketResponse;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "ms_refresh";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthApplicationService authService;
    private final AuthProperties properties;

    @PostMapping("/guest")
    public DataResponse<TokenResponse> guest(HttpServletRequest request, HttpServletResponse response) {
        AuthApplicationService.IssuedTokens issued = authService.guest(request);
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(issued.toResponse());
    }

    @PostMapping("/login")
    public DataResponse<TokenResponse> login(@Valid @RequestBody LoginRequest payload,
                                             HttpServletRequest request,
                                             HttpServletResponse response) {
        AuthApplicationService.IssuedTokens issued = authService.login(payload, request);
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(issued.toResponse());
    }

    @PostMapping("/refresh")
    public DataResponse<TokenResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest request,
            HttpServletResponse response) {
        AuthApplicationService.IssuedTokens issued = authService.refresh(refreshToken, request);
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(issued.toResponse());
    }

    @PostMapping("/logout")
    public BaseResponse logout(HttpServletResponse response) {
        AuthPrincipal principal = AuthContext.get();
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        authService.logout(principal);
        clearRefreshCookie(response);
        return BaseResponse.success();
    }

    @PostMapping("/ws-ticket")
    public DataResponse<WsTicketResponse> wsTicket(HttpServletRequest request) {
        return DataResponse.success(authService.wsTicket(AuthContext.get(), request));
    }

    private void writeRefreshCookie(HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(properties.refreshCookieSecure())
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(properties.refreshCookieSecure())
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
