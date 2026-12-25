package com.lods.authentication.application.service.auth;

import com.lods.authentication.application.assembler.DomainAssembler;
import com.lods.authentication.application.model.auth.*;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.application.port.AuthenticationPort;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.guest.GuestStatus;
import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.token.*;
import com.lods.authentication.domain.port.BearerSessionCache;
import com.lods.authentication.domain.service.*;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectException;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 认证用例编排：组装应用命令、编排 domain 原子操作、收集结果并保持事务边界。
 * 核心跳转：AuthController -> {@link AuthApplicationService} -> domain services。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthApplicationService {

    private static final String GUEST_ROLE_CODE = "GUEST";
    private static final String SYSTEM_ADMIN_ROLE_CODE = "SYSTEM_ADMIN";

    private final RoleDomainService roleService;
    private final TokenDomainService tokenService;
    private final GuestDomainService guestService;
    private final SecurityLogDomainService securityLogService;
    private final PermissionGrantDomainService permissionGrantService;
    private final UserAuthenticationDomainService authenticationService;
    private final RefreshTokenDomainService refreshTokenService;
    private final AuthenticationPort authenticationPort;
    private final BearerSessionCache bearerSessionCache;
    private final SessionApplicationService sessionService;
    private final DomainAssembler domainAssembler;

    /** 游客初始化：创建临时身份并签发令牌。 */
    @Transactional
    public IssuedTokensResult guest(GuestCommand command) {
        AuthPolicy policy = authenticationPort.policy();
        LocalDateTime now = utcNow();
        GuestIdentity guest = guestService.create(domainAssembler.toDomain(
                new GuestWrite(UUID.randomUUID().toString(), GuestStatus.ACTIVE,
                        now, now, now.plus(policy.getGuestTokenTtl()), now, now, 0)));
        return publishBearerSession(issueTokens(new IssueTokensCommand(
                SubjectType.GUEST, guest.getId(),
                GUEST_ROLE_CODE, 0, null, null, policy.getGuestTokenTtl(),
                command.getClientIp(), command.getUserAgent(), policy)));
    }

    /** 账号登录：domain 处理锁定与凭证规则，application 负责审计和令牌签发。 */
    @Transactional
    public IssuedTokensResult login(LoginCommand command) {
        AuthPolicy policy = authenticationPort.policy();
        LocalDateTime now = utcNow();
        UserAuthenticationDomainService.AuthenticationResult result =
                authenticationService.authenticate(domainAssembler.toDomain(
                        new AuthenticateInput(command.getUsername(), command.getPassword(),
                                command.getClientIp(), policy.getMaxLoginFailures(),
                                policy.getLoginLockDuration(), now)));
        AuthenticatedAccount account = domainAssembler.toResult(result);
        if (!account.isAuthenticated()) {
            writeLog(loginFailureLog(account, command, now));
            throw new BizException(AuthErrorCode.AUTH_BAD_CREDENTIALS);
        }

        writeLog(loginSuccessLog(account.getUser(), command, now));
        return publishBearerSession(issueTokens(new IssueTokensCommand(
                SubjectType.USER, account.getUser().getId(),
                account.getUser().getRoleCode(), account.getUser().getPermissionVersion(),
                null, null, policy.getRefreshTokenTtl(), command.getClientIp(),
                command.getUserAgent(), policy)));
    }

    /** 刷新令牌轮换：domain 校验和消费旧令牌，application 签发后继令牌。 */
    @Transactional(noRollbackFor = BizException.class)
    public IssuedTokensResult refresh(RefreshCommand command) {
        if (StringUtils.isBlank(command.getRefreshToken())) {
            throw new BizException(AuthErrorCode.AUTH_REFRESH_TOKEN_REQUIRED);
        }
        AuthPolicy policy = authenticationPort.policy();
        LocalDateTime now = utcNow();
        RefreshContext context = domainAssembler.toResult(refreshTokenService.consume(
                domainAssembler.toDomain(new RefreshInput(
                        authenticationPort.hashToken(command.getRefreshToken()), now))));

        String familyId = context.getCurrent().getFamilyId();
        if (StringUtils.isNotBlank(familyId)) {
            tokenService.revokeAccessByFamily(new TokenDomainService.RevokeAccessFamilyCommand(
                    familyId, RevokeReason.REFRESH_ROTATED, now));
        }
        IssuedTokenBundle issued = issueTokens(new IssueTokensCommand(
                context.getCurrent().getSubjectType(), context.getCurrent().getSubjectId(),
                context.getRoleCode(), context.getPermissionVersion(),
                familyId, context.getCurrent().getId(),
                policy.getRefreshTokenTtl(), command.getClientIp(),
                command.getUserAgent(), policy));
        tokenService.markReplaced(new TokenDomainService.MarkReplacedCommand(
                context.getCurrent().getId(), issued.getResult().getRefreshTokenId()));
        return publishBearerSession(issued);
    }

    /** 登出：撤销当前访问令牌与全部有效刷新令牌。 */
    @Transactional
    public void logout(LogoutCommand command) {
        Actor actor = command.getActor();
        if (actor == null) {
            throw new BizException(AuthErrorCode.AUTH_UNAUTHENTICATED);
        }
        LocalDateTime now = utcNow();
        tokenService.revokeAccess(domainAssembler.toDomain(
                new RevokeAccessInput(actor.getJti(), RevokeReason.LOGOUT, now)));
        tokenService.revokeRefreshBySubject(domainAssembler.toDomain(
                new RevokeSubjectInput(actor.getSubjectType(), actor.getSubjectId(),
                        RevokeReason.LOGOUT, now)));
    }

    /** 当前身份与可见页面，前端鉴权唯一事实来源。 */
    public MeResult me(MeQuery query) {
        Actor actor = requireActor(query.getActor());
        AuthRole role = roleService.findByCode(actor.getRoleCode());
        RoleResult roleResult = domainAssembler.toResult(role);
        List<PageResult> pages = currentPages(actor);
        Set<String> pageCodes = new HashSet<>();
        for (PageResult page : pages) {
            pageCodes.add(page.getCode());
        }

        MeResult result = new MeResult();
        result.setId(actor.getSubjectId());
        result.setNickname(actor.getDisplayName());
        result.setRoleCode(actor.getRoleCode());
        result.setRoleName(roleResult == null ? actor.getRoleCode() : roleResult.getRoleName());
        result.setRoleLevel(roleResult == null ? 0 : roleResult.getRoleLevel());
        result.setPages(pages);
        result.setPermissions(apiPermissions(actor, pageCodes));
        result.setPermissionVersion(actor.getPermissionVersion());
        result.setGuest(actor.getSubjectType() == SubjectType.GUEST);
        return result;
    }

    /** 当前身份可见页面，供前端单独拉取。 */
    public List<PageResult> pages(PagesQuery query) {
        return currentPages(requireActor(query.getActor()));
    }

    /** WebSocket 一次性票据，握手时消费。 */
    @Transactional
    public WsTicketResult wsTicket(WsTicketCommand command) {
        Actor actor = requireActor(command.getActor());
        AuthPolicy policy = authenticationPort.policy();
        String ticket = UUID.randomUUID().toString();
        LocalDateTime now = utcNow();
        tokenService.create(domainAssembler.toDomain(new TokenWrite(
                null, TokenType.WS_TICKET, ticket, authenticationPort.hashToken(ticket),
                actor.getSubjectType(), actor.getSubjectId(), actor.getRoleCode(),
                actor.getPermissionVersion(), null, null, null, "GAME", ClientType.WEB,
                command.getClientIp(), command.getUserAgent(), now,
                now.plus(policy.getWsTicketTtl()), null, null, null, null,
                TokenStatus.ACTIVE)));
        return new WsTicketResult(ticket, policy.getWsTicketTtl().getSeconds());
    }

    private IssuedTokenBundle issueTokens(IssueTokensCommand command) {
        LocalDateTime now = utcNow();
        String accessToken = authenticationPort.issueOpaqueToken();
        String accessJti = UUID.randomUUID().toString();
        String familyId = StringUtils.isNotBlank(command.getFamilyId())
                ? command.getFamilyId() : UUID.randomUUID().toString();
        AuthToken access = tokenService.create(domainAssembler.toDomain(new TokenWrite(
                null, TokenType.ACCESS, accessJti, authenticationPort.hashToken(accessToken),
                command.getSubjectType(), command.getSubjectId(), command.getRoleCode(),
                command.getPermissionVersion(), familyId, null, null, null, ClientType.WEB,
                command.getClientIp(), command.getUserAgent(), now,
                now.plus(command.getPolicy().getAccessTokenTtl()), null, null, null, null,
                TokenStatus.ACTIVE)));

        String rawRefresh = authenticationPort.issueOpaqueToken();
        TokenResult refresh = domainAssembler.toResult(tokenService.create(
                domainAssembler.toDomain(new TokenWrite(
                        null, TokenType.REFRESH, UUID.randomUUID().toString(),
                        authenticationPort.hashToken(rawRefresh), command.getSubjectType(),
                        command.getSubjectId(), command.getRoleCode(),
                        command.getPermissionVersion(),
                        familyId,
                        command.getParentId(), null, null, ClientType.WEB,
                        command.getClientIp(), command.getUserAgent(), now,
                        now.plus(command.getRefreshTtl()), null, null, null, null,
                        TokenStatus.ACTIVE))));
        IssuedTokensResult result = new IssuedTokensResult(accessToken, rawRefresh,
                command.getPolicy().getAccessTokenTtl().getSeconds(), refresh.getId(),
                command.getRefreshTtl());
        return new IssuedTokenBundle(accessToken, access, result);
    }

    private IssuedTokensResult publishBearerSession(IssuedTokenBundle issued) {
        SessionResult session;
        try {
            session = sessionService.verify(
                    new SessionApplicationService.AccessTokenCommand(issued.getRawAccessToken()));
        } catch (BizException exception) {
            throw ProjectException.of(exception.getErrorCode(), exception);
        }
        long expiresAtEpochSecond = issued.getAccess().getExpiresAt()
                .toEpochSecond(ZoneOffset.UTC);
        long ttlSeconds = expiresAtEpochSecond - Instant.now().getEpochSecond();
        if (ttlSeconds <= 0) {
            throw ProjectException.of(AuthErrorCode.AUTH_SESSION_EXPIRED);
        }
        String tokenHash = issued.getAccess().getTokenHash();
        bearerSessionCache.put(BearerSession.builder()
                .subjectId(session.getSubjectId())
                .subjectType(session.getSubjectType().name())
                .roleCode(session.getRoleCode())
                .permissionVersion(session.getPermissionVersion())
                .jti(session.getJti())
                .displayName(session.getDisplayName())
                .permissions(session.getPermissions())
                .expiresAtEpochSecond(expiresAtEpochSecond)
                .tokenHash(tokenHash)
                .build(), Duration.ofSeconds(ttlSeconds));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) {
                        return;
                    }
                    try {
                        bearerSessionCache.delete(tokenHash);
                    } catch (RuntimeException exception) {
                        log.error("Bearer 会话回滚清理失败", exception);
                    }
                }
            });
        }
        return issued.getResult();
    }

    private List<PageResult> currentPages(Actor actor) {
        return domainAssembler.toPages(permissionGrantService.visiblePages(
                actor.getPermissions()));
    }

    private List<String> apiPermissions(Actor actor, Set<String> pageCodes) {
        if (!SYSTEM_ADMIN_ROLE_CODE.equals(actor.getRoleCode())) {
            return List.of();
        }
        return actor.getPermissions().stream()
                .filter(code -> !pageCodes.contains(code))
                .sorted()
                .toList();
    }

    private SecurityLogData loginFailureLog(AuthenticatedAccount account,
                                            LoginCommand command, LocalDateTime now) {
        UserSnapshot user = account.getUser();
        return new SecurityLogData(null, SecurityLogEventType.LOGIN_FAIL, SubjectType.USER,
                user == null ? null : user.getId(), command.getUsername(), null,
                SecurityLogResult.FAIL, account.getFailureReason(), null,
                command.getClientIp(), command.getUserAgent(), now);
    }

    private SecurityLogData loginSuccessLog(UserSnapshot user, LoginCommand command,
                                            LocalDateTime now) {
        return new SecurityLogData(null, SecurityLogEventType.LOGIN_SUCCESS, SubjectType.USER,
                user.getId(), user.getUsername(), null, SecurityLogResult.SUCCESS,
                null, null, command.getClientIp(), command.getUserAgent(), now);
    }

    private void writeLog(SecurityLogData data) {
        securityLogService.append(domainAssembler.toDomain(data));
    }

    private static Actor requireActor(Actor actor) {
        if (actor == null) {
            throw new BizException(AuthErrorCode.AUTH_UNAUTHENTICATED);
        }
        return actor;
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GuestCommand {

        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoginCommand {

        private String username;
        private String password;
        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshCommand {

        private String refreshToken;
        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LogoutCommand {

        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MeQuery {

        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PagesQuery {

        private Actor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WsTicketCommand {

        private Actor actor;
        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MeResult {

        private Long id;
        private String nickname;
        private String roleCode;
        private String roleName;
        private Integer roleLevel;
        private List<PageResult> pages;
        private List<String> permissions;
        private Integer permissionVersion;
        private boolean guest;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WsTicketResult {

        private String ticket;
        private long expiresIn;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthenticatedAccount {

        private boolean authenticated;
        private UserSnapshot user;
        private String failureReason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshContext {

        private TokenResult current;
        private String roleCode;
        private int permissionVersion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthenticateInput {

        private String username;
        private String password;
        private String clientIp;
        private int maxFailures;
        private Duration lockDuration;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefreshInput {

        private String tokenHash;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeAccessInput {

        private String jti;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeSubjectInput {

        private SubjectType subjectType;
        private Long subjectId;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GuestWrite {

        private String guestId;
        private GuestStatus status;
        private LocalDateTime firstSeenAt;
        private LocalDateTime lastSeenAt;
        private LocalDateTime expiresAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private Integer version;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenWrite {

        private Long id;
        private TokenType tokenType;
        private String jti;
        private String tokenHash;
        private SubjectType subjectType;
        private Long subjectId;
        private String roleCode;
        private Integer permissionVersion;
        private String familyId;
        private Long parentId;
        private Long replacedById;
        private String channel;
        private ClientType clientType;
        private String ip;
        private String userAgent;
        private LocalDateTime issuedAt;
        private LocalDateTime expiresAt;
        private LocalDateTime lastActiveAt;
        private LocalDateTime usedAt;
        private LocalDateTime revokedAt;
        private RevokeReason revokeReason;
        private TokenStatus status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    private static class IssueTokensCommand {

        private SubjectType subjectType;
        private Long subjectId;
        private String roleCode;
        private Integer permissionVersion;
        private String familyId;
        private Long parentId;
        private Duration refreshTtl;
        private String clientIp;
        private String userAgent;
        private AuthPolicy policy;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    private static class IssuedTokenBundle {

        private String rawAccessToken;
        private AuthToken access;
        private IssuedTokensResult result;
    }

}
