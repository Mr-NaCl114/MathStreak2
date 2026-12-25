package com.lods.authentication.application;

import com.lods.authentication.application.assembler.DomainAssembler;
import com.lods.authentication.application.model.auth.AuthPolicy;
import com.lods.authentication.application.model.auth.IssuedTokensResult;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.application.port.AuthenticationPort;
import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.model.user.UserStatus;
import com.lods.authentication.domain.port.BearerSessionCache;
import com.lods.authentication.domain.service.GuestDomainService;
import com.lods.authentication.domain.service.PermissionGrantDomainService;
import com.lods.authentication.domain.service.RefreshTokenDomainService;
import com.lods.authentication.domain.service.RoleDomainService;
import com.lods.authentication.domain.service.SecurityLogDomainService;
import com.lods.authentication.domain.service.TokenDomainService;
import com.lods.authentication.domain.service.UserAuthenticationDomainService;
import com.lods.types.auth.BearerSession;
import com.lods.types.error.ProjectException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthApplicationServiceCacheTest {

    @Mock
    private RoleDomainService roleService;

    @Mock
    private TokenDomainService tokenService;

    @Mock
    private GuestDomainService guestService;

    @Mock
    private SecurityLogDomainService securityLogService;

    @Mock
    private PermissionGrantDomainService permissionGrantService;

    @Mock
    private UserAuthenticationDomainService authenticationService;

    @Mock
    private RefreshTokenDomainService refreshTokenService;

    @Mock
    private AuthenticationPort authenticationPort;

    @Mock
    private BearerSessionCache bearerSessionCache;

    @Mock
    private SessionApplicationService sessionService;

    private final DomainAssembler domainAssembler =
            Mappers.getMapper(DomainAssembler.class);
    private final RepoAssembler repoAssembler =
            Mappers.getMapper(RepoAssembler.class);

    private AuthApplicationService service;

    @BeforeEach
    void setUp() {
        service = new AuthApplicationService(
                roleService,
                tokenService,
                guestService,
                securityLogService,
                permissionGrantService,
                authenticationService,
                refreshTokenService,
                authenticationPort,
                bearerSessionCache,
                sessionService,
                domainAssembler);
    }

    @Test
    void guestIssuanceWritesBearerSnapshotWithRemainingSecondsTtl() {
        stubIssuance();
        SessionResult session = guestSession();
        when(sessionService.verify(any())).thenReturn(session);

        long before = Instant.now().getEpochSecond();
        service.guest(new AuthApplicationService.GuestCommand("127.0.0.1", "test-agent"));
        long after = Instant.now().getEpochSecond();

        ArgumentCaptor<BearerSession> sessionCaptor =
                ArgumentCaptor.forClass(BearerSession.class);
        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(bearerSessionCache).put(sessionCaptor.capture(), ttlCaptor.capture());

        BearerSession stored = sessionCaptor.getValue();
        assertThat(stored.getSubjectId()).isEqualTo(55L);
        assertThat(stored.getSubjectType()).isEqualTo("GUEST");
        assertThat(stored.getRoleCode()).isEqualTo("GUEST");
        assertThat(stored.getPermissionVersion()).isZero();
        assertThat(stored.getJti()).isEqualTo("access-jti");
        assertThat(stored.getDisplayName()).isEqualTo("游客");
        assertThat(stored.getPermissions()).containsExactly("GAME_PLAY");
        assertThat(stored.getTokenHash()).isEqualTo("sha256-access-raw");
        assertThat(stored.getExpiresAtEpochSecond())
                .isBetween(before + 119, after + 120);
        assertThat(ttlCaptor.getValue().getSeconds()).isBetween(118L, 120L);
    }

    @Test
    void redisWriteFailurePropagatesBeforeTokensAreReturned() {
        stubIssuance();
        when(sessionService.verify(any())).thenReturn(guestSession());
        doThrow(ProjectException.of(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE))
                .when(bearerSessionCache).put(any(BearerSession.class), any(Duration.class));

        assertThatThrownBy(() -> service.guest(
                new AuthApplicationService.GuestCommand("127.0.0.1", "test-agent")))
                .isInstanceOfSatisfying(ProjectException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE));
    }

    @Test
    void transactionRollbackDeletesPublishedBearerSnapshot() {
        stubIssuance();
        when(sessionService.verify(any())).thenReturn(guestSession());
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.guest(new AuthApplicationService.GuestCommand("127.0.0.1", "test-agent"));
            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager.getSynchronizations()) {
                synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        verify(bearerSessionCache).delete("sha256-access-raw");
    }

    @Test
    void refreshRotationRevokesOldFamilyAccessAndWritesReplacementSession() {
        AuthPolicy policy = policy(Duration.ofSeconds(60));
        policy.setRefreshTokenTtl(Duration.ofDays(1));
        when(authenticationPort.policy()).thenReturn(policy);
        when(authenticationPort.issueOpaqueToken()).thenReturn("new-access", "new-refresh");
        when(authenticationPort.hashToken(anyString()))
                .thenAnswer(invocation -> "sha256-" + invocation.getArgument(0));
        when(refreshTokenService.consume(any())).thenReturn(
                new RefreshTokenDomainService.RefreshContext(
                        activeRefreshToken(), "ANSWERER", 7));
        when(tokenService.create(any(AuthToken.class))).thenAnswer(invocation -> {
            AuthToken token = invocation.getArgument(0);
            token.setId(token.getTokenType() == TokenType.ACCESS ? 101L : 202L);
            return token;
        });
        SessionResult session = guestSession();
        session.setSubjectId(42L);
        session.setSubjectType(SubjectType.USER);
        session.setRoleCode("ANSWERER");
        session.setPermissionVersion(7);
        session.setDisplayName("答题人");
        when(sessionService.verify(any())).thenReturn(session);

        IssuedTokensResult result = service.refresh(
                new AuthApplicationService.RefreshCommand("old-refresh", "127.0.0.1", "test"));

        assertThat(result.getAccessToken()).isEqualTo("new-access");
        ArgumentCaptor<TokenDomainService.RevokeAccessFamilyCommand> revokeCaptor =
                ArgumentCaptor.forClass(TokenDomainService.RevokeAccessFamilyCommand.class);
        verify(tokenService).revokeAccessByFamily(revokeCaptor.capture());
        assertThat(revokeCaptor.getValue().getFamilyId()).isEqualTo("family-1");
        assertThat(revokeCaptor.getValue().getReason())
                .isEqualTo(RevokeReason.REFRESH_ROTATED);
        ArgumentCaptor<TokenDomainService.MarkReplacedCommand> replacedCaptor =
                ArgumentCaptor.forClass(TokenDomainService.MarkReplacedCommand.class);
        verify(tokenService).markReplaced(replacedCaptor.capture());
        assertThat(replacedCaptor.getValue().getId()).isEqualTo(99L);
        assertThat(replacedCaptor.getValue().getReplacedById()).isEqualTo(202L);
        ArgumentCaptor<BearerSession> sessionCaptor =
                ArgumentCaptor.forClass(BearerSession.class);
        verify(bearerSessionCache).put(sessionCaptor.capture(), any(Duration.class));
        assertThat(sessionCaptor.getValue().getTokenHash()).isEqualTo("sha256-new-access");
    }

    private void stubIssuance() {
        AuthPolicy policy = policy(Duration.ofSeconds(120));
        when(authenticationPort.policy()).thenReturn(policy);
        when(authenticationPort.issueOpaqueToken()).thenReturn("access-raw", "refresh-raw");
        when(authenticationPort.hashToken(anyString()))
                .thenAnswer(invocation -> "sha256-" + invocation.getArgument(0));
        GuestIdentity guest = new GuestIdentity();
        guest.setId(55L);
        when(guestService.create(any())).thenReturn(guest);
        when(tokenService.create(any(AuthToken.class))).thenAnswer(invocation -> {
            AuthToken token = invocation.getArgument(0);
            token.setId(token.getTokenType() == TokenType.ACCESS ? 101L : 202L);
            return token;
        });
    }

    private AuthPolicy policy(Duration accessTtl) {
        AuthPolicy policy = new AuthPolicy();
        policy.setAccessTokenTtl(accessTtl);
        policy.setGuestTokenTtl(Duration.ofMinutes(5));
        policy.setRefreshTokenTtl(Duration.ofDays(1));
        return policy;
    }

    private SessionResult guestSession() {
        SessionResult session = new SessionResult();
        session.setSubjectId(55L);
        session.setSubjectType(SubjectType.GUEST);
        session.setRoleCode("GUEST");
        session.setPermissionVersion(0);
        session.setJti("access-jti");
        session.setDisplayName("游客");
        session.setPermissions(Set.of("GAME_PLAY"));
        return session;
    }

    private AuthToken activeRefreshToken() {
        AuthToken token = new AuthToken();
        token.setId(99L);
        token.setTokenType(TokenType.REFRESH);
        token.setJti("old-refresh-jti");
        token.setFamilyId("family-1");
        token.setSubjectType(SubjectType.USER);
        token.setSubjectId(42L);
        token.setRoleCode("ANSWERER");
        token.setPermissionVersion(6);
        token.setStatus(TokenStatus.ACTIVE);
        token.setExpiresAt(LocalDateTime.now().plusDays(1));
        return token;
    }
}
