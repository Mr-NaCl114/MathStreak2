package com.lods.authentication.application;

import com.lods.authentication.application.assembler.*;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthRole;
import com.lods.authentication.domain.model.AuthToken;
import com.lods.authentication.domain.model.AuthUser;
import com.lods.authentication.domain.model.GuestIdentity;
import com.lods.authentication.domain.service.*;
import com.lods.authentication.infrastructure.config.AuthProperties;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.infrastructure.security.JwtProvider;
import com.lods.authentication.infrastructure.security.PasswordHasher;
import com.lods.authentication.interfaces.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * 认证用例编排：事务边界在本层，表操作与业务规则在 domain，对象转换在 assembler。
 */
@Service
@RequiredArgsConstructor
public class AuthApplicationService {

    private static final String REFRESH = "REFRESH";
    private static final String USER = "USER";
    private static final String GUEST = "GUEST";
    private static final String SYSTEM_ADMIN = "SYSTEM_ADMIN";
    private static final String ACTIVE = "ACTIVE";
    private static final String CLIENT_TYPE = "WEB";

    private final UserDomainService userService;
    private final RoleDomainService roleService;
    private final TokenDomainService tokenService;
    private final GuestDomainService guestService;
    private final SecurityLogDomainService securityLogService;
    private final PermissionGrantDomainService permissionGrantService;
    private final LoginAttemptDomainService loginAttemptService;
    private final JwtProvider jwtProvider;
    private final AuthProperties properties;

    private final TokenAssembler tokenAssembler;
    private final GuestAssembler guestAssembler;
    private final SecurityLogAssembler securityLogAssembler;
    private final PermissionAssembler permissionAssembler;
    private final MeAssembler meAssembler;

    /** 游客初始化：签发临时身份与令牌 */
    @Transactional
    public IssuedTokens guest(HttpServletRequest request) {
        LocalDateTime now = utcNow();
        GuestIdentity guest = guestAssembler.toGuest(
                UUID.randomUUID().toString(), now, now.plus(properties.guestTokenTtl()));
        guestService.create(guest);

        return issueTokens(GUEST, guest.getId(), GUEST, 0, null, null,
                properties.guestTokenTtl(), request);
    }

    /** 账号登录：失败计数、锁定、审计 */
    @Transactional
    public IssuedTokens login(LoginRequest payload, HttpServletRequest request) {
        if (loginAttemptService.locked(payload.getUsername(), properties.maxLoginFailures())) {
            throw new BizException("423", "尝试次数过多，请稍后再试", 423);
        }

        AuthUser user = userService.findByUsername(payload.getUsername());

        if (user == null || !ACTIVE.equals(user.getStatus())
                || !PasswordHasher.matches(payload.getPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(payload.getUsername(), properties.loginLockDuration());
            writeLog("LOGIN_FAIL", USER, user == null ? null : user.getId(),
                    payload.getUsername(), null, "FAIL", "BAD_CREDENTIAL", null, request);
            throw BizException.unauthorized("用户名或密码错误");
        }

        loginAttemptService.reset(payload.getUsername());

        user.setLastLoginAt(utcNow());
        user.setLastLoginIp(clientIp(request));
        userService.update(user);

        writeLog("LOGIN_SUCCESS", USER, user.getId(), user.getUsername(),
                null, "SUCCESS", null, null, request);

        return issueTokens(USER, user.getId(), user.getRoleCode(),
                user.getPermissionVersion(), null, null, properties.refreshTokenTtl(), request);
    }

    /** 刷新令牌轮换：检测到重放则整族撤销 */
    @Transactional
    public IssuedTokens refresh(String rawToken, HttpServletRequest request) {
        if (rawToken == null || rawToken.isBlank()) {
            throw BizException.unauthorized("缺少刷新令牌");
        }

        AuthToken current = tokenService.findByHashAndType(sha256(rawToken), REFRESH);

        if (current == null) {
            throw BizException.unauthorized("刷新令牌无效");
        }
        if ("USED".equals(current.getStatus())) {
            tokenService.revokeFamily(current.getFamilyId(), "REUSE_DETECTED", utcNow());
            throw BizException.unauthorized("刷新令牌已失效");
        }
        if (!ACTIVE.equals(current.getStatus())) {
            throw BizException.unauthorized("刷新令牌已失效");
        }
        if (current.getExpiresAt().isBefore(utcNow())) {
            throw BizException.unauthorized("刷新令牌已过期");
        }

        String roleCode;
        int permissionVersion;
        if (USER.equals(current.getSubjectType())) {
            AuthUser user = userService.findById(current.getSubjectId());
            if (user == null || !ACTIVE.equals(user.getStatus())) {
                throw BizException.unauthorized("账户不可用");
            }
            roleCode = user.getRoleCode();
            permissionVersion = user.getPermissionVersion();
        } else {
            GuestIdentity guest = guestService.findById(current.getSubjectId());
            if (!guestService.isUsable(guest, utcNow())) {
                throw BizException.unauthorized("游客身份已失效");
            }
            roleCode = GUEST;
            permissionVersion = 0;
        }

        current.setStatus("USED");
        current.setUsedAt(utcNow());
        tokenService.update(current);

        IssuedTokens issued = issueTokens(current.getSubjectType(), current.getSubjectId(),
                roleCode, permissionVersion, current.getFamilyId(), current.getId(),
                properties.refreshTokenTtl(), request);

        AuthToken replacement = tokenService.findById(issued.getRefreshTokenId());
        current.setReplacedById(replacement.getId());
        tokenService.update(current);

        return issued;
    }

    /** 登出：撤销当前访问令牌与全部刷新令牌 */
    @Transactional
    public void logout(AuthPrincipal principal) {
        if (principal == null) {
            return;
        }
        LocalDateTime now = utcNow();
        tokenService.revokeAccess(principal.getJti(), "LOGOUT", now);
        tokenService.revokeRefreshBySubject(principal.getSubjectType(), principal.getSubjectId(),
                "LOGOUT", now);
    }

    /** 当前身份与可见页面，前端鉴权唯一事实来源 */
    public MeResponse me(AuthPrincipal principal) {
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }

        AuthRole role = roleService.findByCode(principal.getRoleCode());
        List<PageResponse> pages = permissionAssembler.toPages(
                permissionGrantService.visiblePages(principal.getPermissions()));
        Set<String> pageCodes = new HashSet<>();
        for (PageResponse page : pages) {
            pageCodes.add(page.getCode());
        }

        return meAssembler.toMe(
                principal,
                role == null ? principal.getRoleCode() : role.getRoleName(),
                role == null ? 0 : role.getRoleLevel(),
                pages,
                apiPermissions(principal, pageCodes),
                GUEST.equals(principal.getSubjectType()));
    }

    /** 当前身份可见的页面，供前端单独拉取 */
    public List<PageResponse> pages(AuthPrincipal principal) {
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        return permissionAssembler.toPages(
                permissionGrantService.visiblePages(principal.getPermissions()));
    }

    /** WebSocket 一次性票据，握手时消费 */
    @Transactional
    public WsTicketResponse wsTicket(AuthPrincipal principal, HttpServletRequest request) {
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        String ticket = UUID.randomUUID().toString();
        LocalDateTime now = utcNow();

        tokenService.create(tokenAssembler.toWsTicket(
                ticket, sha256(ticket), principal.getSubjectType(), principal.getSubjectId(),
                principal.getRoleCode(), principal.getPermissionVersion(), CLIENT_TYPE,
                clientIp(request), request.getHeader("User-Agent"),
                now, now.plus(properties.wsTicketTtl())));

        return new WsTicketResponse(ticket, properties.wsTicketTtl().getSeconds());
    }

    private IssuedTokens issueTokens(String subjectType, Long subjectId, String roleCode,
                                     Integer permissionVersion, String familyId, Long parentId,
                                     Duration refreshTtlValue, HttpServletRequest request) {
        LocalDateTime now = utcNow();
        String jti = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(properties.accessTokenTtl());

        String accessToken = jwtProvider.issue(subjectId, subjectType, roleCode,
                permissionVersion, jti, expiresAt);

        tokenService.create(tokenAssembler.toAccessToken(
                jti, subjectType, subjectId, roleCode, permissionVersion, CLIENT_TYPE,
                clientIp(request), request.getHeader("User-Agent"),
                now, LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC)));

        String rawRefresh = randomToken();
        AuthToken refresh = tokenService.create(tokenAssembler.toRefreshToken(
                UUID.randomUUID().toString(), sha256(rawRefresh), subjectType, subjectId, roleCode,
                permissionVersion, familyId == null ? UUID.randomUUID().toString() : familyId, parentId,
                CLIENT_TYPE, clientIp(request), request.getHeader("User-Agent"),
                now, now.plus(refreshTtlValue)));

        return new IssuedTokens(accessToken, rawRefresh, properties.accessTokenTtl().getSeconds(),
                refresh.getId(), refreshTtlValue);
    }

    /**
     * 可执行 API 权限码只下发给系统管理员，其余角色一律空列表。
     * 服务端仍对所有 API 做强校验，这里只是不把能力清单交给下级角色。
     */
    private List<String> apiPermissions(AuthPrincipal principal, Set<String> pageCodes) {
        if (!SYSTEM_ADMIN.equals(principal.getRoleCode())) {
            return List.of();
        }
        List<String> codes = new ArrayList<>();
        for (String code : principal.getPermissions()) {
            if (!pageCodes.contains(code)) {
                codes.add(code);
            }
        }
        Collections.sort(codes);
        return codes;
    }

    private void writeLog(String eventType, String subjectType, Long subjectId, String identifier,
                          Long operatorId, String result, String reason, String detail,
                          HttpServletRequest request) {
        securityLogService.append(securityLogAssembler.toLog(
                eventType, subjectType, subjectId, identifier, operatorId, result, reason, detail,
                clientIp(request), request.getHeader("User-Agent"), utcNow()));
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BizException("500", "令牌摘要失败", 500);
        }
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    /** 签发结果：refresh 只回传给控制器写 Cookie，不进入响应体 */
    @Getter
    @RequiredArgsConstructor
    public static final class IssuedTokens {

        private final String accessToken;
        private final String refreshToken;
        private final long expiresIn;
        private final Long refreshTokenId;
        /** 刷新令牌有效期，控制器据此设置 Cookie 的 Max-Age（游客与登录用户不同） */
        private final Duration refreshTtl;

        public TokenResponse toResponse() {
            return new TokenResponse(accessToken, expiresIn);
        }
    }
}
