package com.lods.authentication.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.*;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.infrastructure.security.JwtProvider;
import com.lods.authentication.infrastructure.security.PasswordHasher;
import com.lods.authentication.interfaces.dto.LoginRequest;
import com.lods.authentication.interfaces.dto.MeResponse;
import com.lods.authentication.interfaces.dto.TokenResponse;
import com.lods.authentication.interfaces.dto.WsTicketResponse;
import com.lods.authentication.repo.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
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

@Service
public class AuthApplicationService {

    private static final String ACCESS = "ACCESS";
    private static final String REFRESH = "REFRESH";
    private static final String WS_TICKET = "WS_TICKET";
    private static final String USER = "USER";
    private static final String GUEST = "GUEST";
    private static final String ACTIVE = "ACTIVE";
    private static final String FAIL_KEY_PREFIX = "ms:auth:fail:";

    private final AuthUserMapper userMapper;
    private final AuthRoleMapper roleMapper;
    private final AuthTokenMapper tokenMapper;
    private final GuestIdentityMapper guestMapper;
    private final SecurityLogMapper securityLogMapper;
    private final PermissionService permissionService;
    private final JwtProvider jwtProvider;
    private final StringRedisTemplate redisTemplate;

    private final Duration accessTtl;
    private final Duration refreshTtl;
    private final Duration guestTtl;
    private final Duration wsTicketTtl;
    private final int maxLoginFailures;
    private final Duration loginLockDuration;

    public AuthApplicationService(AuthUserMapper userMapper,
                                  AuthRoleMapper roleMapper,
                                  AuthTokenMapper tokenMapper,
                                  GuestIdentityMapper guestMapper,
                                  SecurityLogMapper securityLogMapper,
                                  PermissionService permissionService,
                                  JwtProvider jwtProvider,
                                  StringRedisTemplate redisTemplate,
                                  @Value("${ms.auth.access-token-ttl:30m}") Duration accessTtl,
                                  @Value("${ms.auth.refresh-token-ttl:14d}") Duration refreshTtl,
                                  @Value("${ms.auth.guest-token-ttl:7d}") Duration guestTtl,
                                  @Value("${ms.auth.ws-ticket-ttl:45s}") Duration wsTicketTtl,
                                  @Value("${ms.auth.max-login-failures:5}") int maxLoginFailures,
                                  @Value("${ms.auth.login-lock-duration:15m}") Duration loginLockDuration) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.tokenMapper = tokenMapper;
        this.guestMapper = guestMapper;
        this.securityLogMapper = securityLogMapper;
        this.permissionService = permissionService;
        this.jwtProvider = jwtProvider;
        this.redisTemplate = redisTemplate;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
        this.guestTtl = guestTtl;
        this.wsTicketTtl = wsTicketTtl;
        this.maxLoginFailures = maxLoginFailures;
        this.loginLockDuration = loginLockDuration;
    }

    /** 游客初始化：签发临时身份与令牌 */
    @Transactional
    public IssuedTokens guest(HttpServletRequest request) {
        LocalDateTime now = utcNow();

        GuestIdentity guest = new GuestIdentity();
        guest.setGuestId(UUID.randomUUID().toString());
        guest.setStatus(ACTIVE);
        guest.setFirstSeenAt(now);
        guest.setLastSeenAt(now);
        guest.setExpiresAt(now.plus(guestTtl));
        guest.setCreatedAt(now);
        guest.setUpdatedAt(now);
        guest.setVersion(0);
        guestMapper.insert(guest);

        return issueTokens(GUEST, guest.getId(), GUEST, 0, null, null, guestTtl, request);
    }

    /** 账号登录：失败计数、锁定、审计 */
    @Transactional
    public IssuedTokens login(LoginRequest payload, HttpServletRequest request) {
        String failKey = FAIL_KEY_PREFIX + payload.getUsername();
        String failures = redisTemplate.opsForValue().get(failKey);
        if (failures != null && Integer.parseInt(failures) >= maxLoginFailures) {
            throw new BizException("423", "尝试次数过多，请稍后再试", 423);
        }

        AuthUser user = userMapper.selectOne(new LambdaQueryWrapper<AuthUser>()
                .eq(AuthUser::getUsername, payload.getUsername()));

        if (user == null || !ACTIVE.equals(user.getStatus())
                || !PasswordHasher.matches(payload.getPassword(), user.getPasswordHash())) {
            Long count = redisTemplate.opsForValue().increment(failKey);
            if (count != null && count == 1L) {
                redisTemplate.expire(failKey, loginLockDuration);
            }
            writeLog("LOGIN_FAIL", USER, user == null ? null : user.getId(),
                    payload.getUsername(), null, "FAIL", "BAD_CREDENTIAL", null, request);
            throw BizException.unauthorized("用户名或密码错误");
        }

        redisTemplate.delete(failKey);

        LocalDateTime now = utcNow();
        user.setLastLoginAt(now);
        user.setLastLoginIp(clientIp(request));
        userMapper.updateById(user);

        writeLog("LOGIN_SUCCESS", USER, user.getId(), user.getUsername(),
                null, "SUCCESS", null, null, request);

        return issueTokens(USER, user.getId(), user.getRoleCode(),
                user.getPermissionVersion(), null, null, refreshTtl, request);
    }

    /** 刷新令牌轮换：检测到重放则整族撤销 */
    @Transactional
    public IssuedTokens refresh(String rawToken, HttpServletRequest request) {
        if (rawToken == null || rawToken.isBlank()) {
            throw BizException.unauthorized("缺少刷新令牌");
        }

        AuthToken current = tokenMapper.selectOne(new LambdaQueryWrapper<AuthToken>()
                .eq(AuthToken::getTokenHash, sha256(rawToken))
                .eq(AuthToken::getTokenType, REFRESH));

        if (current == null) {
            throw BizException.unauthorized("刷新令牌无效");
        }
        if ("USED".equals(current.getStatus())) {
            revokeFamily(current.getFamilyId(), "REUSE_DETECTED");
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
            AuthUser user = userMapper.selectById(current.getSubjectId());
            if (user == null || !ACTIVE.equals(user.getStatus())) {
                throw BizException.unauthorized("账户不可用");
            }
            roleCode = user.getRoleCode();
            permissionVersion = user.getPermissionVersion();
        } else {
            GuestIdentity guest = guestMapper.selectById(current.getSubjectId());
            if (guest == null || !ACTIVE.equals(guest.getStatus())) {
                throw BizException.unauthorized("游客身份已失效");
            }
            roleCode = GUEST;
            permissionVersion = 0;
        }

        current.setStatus("USED");
        current.setUsedAt(utcNow());
        tokenMapper.updateById(current);

        IssuedTokens issued = issueTokens(current.getSubjectType(), current.getSubjectId(),
                roleCode, permissionVersion, current.getFamilyId(), current.getId(),
                refreshTtl, request);

        AuthToken replacement = tokenMapper.selectById(issued.getRefreshTokenId());
        current.setReplacedById(replacement.getId());
        tokenMapper.updateById(current);

        return issued;
    }

    /** 登出：撤销当前访问令牌与全部刷新令牌 */
    @Transactional
    public void logout(AuthPrincipal principal) {
        if (principal == null) {
            return;
        }
        LocalDateTime now = utcNow();

        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getJti, principal.getJti())
                .eq(AuthToken::getTokenType, ACCESS)
                .set(AuthToken::getStatus, "REVOKED")
                .set(AuthToken::getRevokedAt, now)
                .set(AuthToken::getRevokeReason, "LOGOUT"));

        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getSubjectType, principal.getSubjectType())
                .eq(AuthToken::getSubjectId, principal.getSubjectId())
                .eq(AuthToken::getTokenType, REFRESH)
                .eq(AuthToken::getStatus, ACTIVE)
                .set(AuthToken::getStatus, "REVOKED")
                .set(AuthToken::getRevokedAt, now)
                .set(AuthToken::getRevokeReason, "LOGOUT"));
    }

    /** 当前身份与生效权限，前端鉴权唯一事实来源 */
    public MeResponse me(AuthPrincipal principal) {
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }

        AuthRole role = roleMapper.selectOne(new LambdaQueryWrapper<AuthRole>()
                .eq(AuthRole::getRoleCode, principal.getRoleCode()));

        MeResponse response = new MeResponse();
        response.setId(principal.getSubjectId());
        response.setNickname(principal.getDisplayName());
        response.setRoleCode(principal.getRoleCode());
        response.setRoleName(role == null ? principal.getRoleCode() : role.getRoleName());
        response.setRoleLevel(role == null ? 0 : role.getRoleLevel());
        List<String> permissions = new ArrayList<>(principal.getPermissions());
        permissions.sort(Comparator.naturalOrder());
        response.setPermissions(permissions);
        response.setPermissionVersion(principal.getPermissionVersion());
        response.setGuest(GUEST.equals(principal.getSubjectType()));
        return response;
    }

    /** WebSocket 一次性票据，握手时消费 */
    @Transactional
    public WsTicketResponse wsTicket(AuthPrincipal principal, HttpServletRequest request) {
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        String ticket = UUID.randomUUID().toString();
        LocalDateTime now = utcNow();

        AuthToken token = new AuthToken();
        token.setTokenType(WS_TICKET);
        token.setJti(ticket);
        token.setTokenHash(sha256(ticket));
        token.setSubjectType(principal.getSubjectType());
        token.setSubjectId(principal.getSubjectId());
        token.setRoleCode(principal.getRoleCode());
        token.setPermissionVersion(principal.getPermissionVersion());
        token.setChannel("GAME");
        token.setClientType("WEB");
        token.setIp(clientIp(request));
        token.setUserAgent(request.getHeader("User-Agent"));
        token.setIssuedAt(now);
        token.setExpiresAt(now.plus(wsTicketTtl));
        token.setStatus(ACTIVE);
        tokenMapper.insert(token);

        return new WsTicketResponse(ticket, wsTicketTtl.getSeconds());
    }

    private IssuedTokens issueTokens(String subjectType, Long subjectId, String roleCode,
                                     Integer permissionVersion, String familyId, Long parentId,
                                     Duration refreshTtlValue, HttpServletRequest request) {
        LocalDateTime now = utcNow();
        String jti = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(accessTtl);

        String accessToken = jwtProvider.issue(subjectId, subjectType, roleCode,
                permissionVersion, jti, expiresAt);

        AuthToken access = new AuthToken();
        access.setTokenType(ACCESS);
        access.setJti(jti);
        access.setSubjectType(subjectType);
        access.setSubjectId(subjectId);
        access.setRoleCode(roleCode);
        access.setPermissionVersion(permissionVersion);
        access.setClientType("WEB");
        access.setIp(clientIp(request));
        access.setUserAgent(request.getHeader("User-Agent"));
        access.setIssuedAt(now);
        access.setExpiresAt(LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
        access.setStatus(ACTIVE);
        tokenMapper.insert(access);

        String rawRefresh = randomToken();
        AuthToken refresh = new AuthToken();
        refresh.setTokenType(REFRESH);
        refresh.setJti(UUID.randomUUID().toString());
        refresh.setTokenHash(sha256(rawRefresh));
        refresh.setSubjectType(subjectType);
        refresh.setSubjectId(subjectId);
        refresh.setRoleCode(roleCode);
        refresh.setPermissionVersion(permissionVersion);
        refresh.setFamilyId(familyId == null ? UUID.randomUUID().toString() : familyId);
        refresh.setParentId(parentId);
        refresh.setClientType("WEB");
        refresh.setIp(clientIp(request));
        refresh.setUserAgent(request.getHeader("User-Agent"));
        refresh.setIssuedAt(now);
        refresh.setExpiresAt(now.plus(refreshTtlValue));
        refresh.setStatus(ACTIVE);
        tokenMapper.insert(refresh);

        return new IssuedTokens(accessToken, rawRefresh, accessTtl.getSeconds(), refresh.getId());
    }

    private void revokeFamily(String familyId, String reason) {
        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getFamilyId, familyId)
                .eq(AuthToken::getStatus, ACTIVE)
                .set(AuthToken::getStatus, "REVOKED")
                .set(AuthToken::getRevokedAt, utcNow())
                .set(AuthToken::getRevokeReason, reason));
    }

    private void writeLog(String eventType, String subjectType, Long subjectId, String identifier,
                          Long operatorId, String result, String reason, String detail,
                          HttpServletRequest request) {
        SecurityLog log = new SecurityLog();
        log.setEventType(eventType);
        log.setSubjectType(subjectType);
        log.setSubjectId(subjectId);
        log.setIdentifier(identifier);
        log.setOperatorId(operatorId);
        log.setResult(result);
        log.setReason(reason);
        log.setDetail(detail);
        log.setIp(clientIp(request));
        log.setUserAgent(request.getHeader("User-Agent"));
        log.setCreatedAt(utcNow());
        securityLogMapper.insert(log);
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
    public static final class IssuedTokens {

        private final String accessToken;
        private final String refreshToken;
        private final long expiresIn;
        private final Long refreshTokenId;

        public IssuedTokens(String accessToken, String refreshToken, long expiresIn, Long refreshTokenId) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.expiresIn = expiresIn;
            this.refreshTokenId = refreshTokenId;
        }

        public String getAccessToken() {
            return accessToken;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public long getExpiresIn() {
            return expiresIn;
        }

        public Long getRefreshTokenId() {
            return refreshTokenId;
        }

        public TokenResponse toResponse() {
            return new TokenResponse(accessToken, expiresIn);
        }
    }
}
