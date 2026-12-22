package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.interfaces.security.BearerTokenResolver;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.IntrospectResponse;
import com.lods.util.InternalAuthMaterial;
import com.lods.types.response.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 可信服务间认证端点，身份与权限校验仍由 {@link SessionApplicationService} 完成。
 * 核心跳转：Gateway -> {@link InternalAuthController} -> SessionApplicationService。
 */
@RestController
@RequestMapping("/internal/auth")
@RequiredArgsConstructor
public class InternalAuthController {

    public static final String INTERNAL_AUTH_KEY_HEADER = "X-Internal-Auth-Key";

    private static final byte[] EXPECTED_INTERNAL_AUTH_KEY =
            InternalAuthMaterial.internalAuthKey().getBytes(StandardCharsets.UTF_8);

    private final SessionApplicationService sessionService;
    private final InterfaceAssembler assembler;

    @PostMapping("/introspect")
    public DataResponse<IntrospectResponse> introspect(
            @RequestHeader(name = INTERNAL_AUTH_KEY_HEADER, required = false) String internalKey,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {

        validateInternalKey(internalKey);
        String accessToken = BearerTokenResolver.resolve(authorization);
        SessionResult session = sessionService.verify(
                new SessionApplicationService.AccessTokenCommand(accessToken));
        return DataResponse.success(assembler.toIntrospectResponse(session));
    }

    private void validateInternalKey(String providedKey) {
        if (providedKey == null
                || !MessageDigest.isEqual(
                EXPECTED_INTERNAL_AUTH_KEY,
                providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new BizException(AuthErrorCode.AUTH_INTERNAL_UNAUTHORIZED);
        }
    }
}
