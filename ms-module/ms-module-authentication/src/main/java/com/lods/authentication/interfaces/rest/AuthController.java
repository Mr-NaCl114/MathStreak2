package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.model.auth.IssuedTokensResult;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.AuthInputs;
import com.lods.authentication.interfaces.model.auth.LoginRequest;
import com.lods.authentication.interfaces.model.auth.TokenResponse;
import com.lods.authentication.interfaces.model.auth.WsTicketResponse;
import com.lods.authentication.interfaces.security.RequestContextExtractor;
import com.lods.authentication.interfaces.model.auth.WebActor;
import com.lods.authentication.interfaces.security.WebAuthContext;
import com.lods.types.response.BaseResponse;
import com.lods.types.response.DataResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * 认证 HTTP 适配器：提取请求上下文、调用 application、写 Cookie 与响应。
 * 核心跳转：HTTP -> {@link AuthController} -> AuthApplicationService。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "ms_refresh";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthApplicationService authService;
    private final InterfaceAssembler assembler;

    @Value("${ms.auth.refresh-cookie-secure:false}")
    private boolean refreshCookieSecure;

    @PostMapping("/guest")
    public DataResponse<TokenResponse> guest(HttpServletRequest request,
                                             HttpServletResponse response) {
        IssuedTokensResult issued = authService.guest(assembler.toCommand(
                new AuthInputs.Guest(RequestContextExtractor.clientIp(request),
                        RequestContextExtractor.userAgent(request))));
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(assembler.toResponse(issued));
    }

    @PostMapping("/login")
    public DataResponse<TokenResponse> login(@Valid @RequestBody LoginRequest payload,
                                             HttpServletRequest request,
                                             HttpServletResponse response) {
        IssuedTokensResult issued = authService.login(assembler.toCommand(
                AuthInputs.Login.from(payload, RequestContextExtractor.clientIp(request),
                        RequestContextExtractor.userAgent(request))));
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(assembler.toResponse(issued));
    }

    @PostMapping("/refresh")
    public DataResponse<TokenResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest request,
            HttpServletResponse response) {
        IssuedTokensResult issued = authService.refresh(assembler.toCommand(
                new AuthInputs.Refresh(refreshToken,
                        RequestContextExtractor.clientIp(request),
                        RequestContextExtractor.userAgent(request))));
        writeRefreshCookie(response, issued.getRefreshToken(), issued.getRefreshTtl());
        return DataResponse.success(assembler.toResponse(issued));
    }

    @PostMapping("/logout")
    public BaseResponse logout(HttpServletResponse response) {
        WebActor actor = WebAuthContext.get();
        authService.logout(assembler.toLogoutCommand(
                new AuthInputs.Authenticated(actor)));
        clearRefreshCookie(response);
        return BaseResponse.success();
    }

    @PostMapping("/ws-ticket")
    public DataResponse<WsTicketResponse> wsTicket(HttpServletRequest request) {
        return DataResponse.success(assembler.toResponse(authService.wsTicket(
                assembler.toCommand(new AuthInputs.WsTicket(WebAuthContext.get(),
                        RequestContextExtractor.clientIp(request),
                        RequestContextExtractor.userAgent(request))))));
    }

    private void writeRefreshCookie(HttpServletResponse response, String value, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build()
                .toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build()
                .toString());
    }
}
