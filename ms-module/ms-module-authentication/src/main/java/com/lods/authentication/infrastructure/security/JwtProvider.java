package com.lods.authentication.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lods.authentication.domain.exception.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量 JWT（HS256）。载荷只放身份标识与权限版本，权限集合不进令牌。
 */
@Component
public class JwtProvider {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HMAC = "HmacSHA256";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final byte[] secret;
    private final String issuer;

    public JwtProvider(@Value("${ms.auth.issuer:mathstreak}") String issuer,
                       @Value("${ms.auth.jwt-secret}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("ms.auth.jwt-secret 至少需要 32 字节");
        }
        this.issuer = issuer;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String issue(Long subjectId, String subjectType, String roleCode,
                        Integer permissionVersion, String jti, Instant expiresAt) {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("iss", issuer);
        payload.put("sub", String.valueOf(subjectId));
        payload.put("typ", subjectType);
        payload.put("role", roleCode);
        payload.put("pv", permissionVersion == null ? 0 : permissionVersion);
        payload.put("jti", jti);
        payload.put("iat", Instant.now().getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String signingInput = encode(header) + "." + encode(payload);
        return signingInput + "." + sign(signingInput);
    }

    public JwtClaims parse(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw BizException.unauthorized("令牌格式错误");
        }
        String expected = sign(parts[0] + "." + parts[1]);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                parts[2].getBytes(StandardCharsets.US_ASCII))) {
            throw BizException.unauthorized("令牌签名校验失败");
        }

        Map<String, Object> payload = decode(parts[1]);
        long exp = ((Number) payload.get("exp")).longValue();
        if (Instant.now().getEpochSecond() >= exp) {
            throw BizException.unauthorized("令牌已过期");
        }
        return new JwtClaims(
                Long.valueOf(String.valueOf(payload.get("sub"))),
                String.valueOf(payload.get("typ")),
                String.valueOf(payload.get("role")),
                ((Number) payload.getOrDefault("pv", 0)).intValue(),
                String.valueOf(payload.get("jti")),
                Instant.ofEpochSecond(exp));
    }

    private String encode(Map<String, Object> value) {
        try {
            return ENCODER.encodeToString(objectMapper.writeValueAsBytes(value));
        } catch (Exception e) {
            throw new BizException("500", "令牌生成失败", 500);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> decode(String part) {
        try {
            return objectMapper.readValue(DECODER.decode(part), Map.class);
        } catch (Exception e) {
            throw BizException.unauthorized("令牌载荷无法解析");
        }
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(secret, HMAC));
            return ENCODER.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BizException("500", "令牌签名失败", 500);
        }
    }
}
