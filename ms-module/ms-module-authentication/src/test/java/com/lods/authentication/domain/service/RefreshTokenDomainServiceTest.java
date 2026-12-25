package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenDomainServiceTest {

    @Mock
    private TokenDomainService tokenService;

    @Mock
    private UserDomainService userService;

    @Mock
    private GuestDomainService guestService;

    private RefreshTokenDomainService service;
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 24, 10, 0);

    @BeforeEach
    void setUp() {
        service = new RefreshTokenDomainService(tokenService, userService, guestService);
    }

    @Test
    void reusedRefreshTokenRevokesFamily() {
        AuthToken current = token("family-1", "jti-1");
        current.setStatus(TokenStatus.USED);
        when(tokenService.findByHashAndType(any())).thenReturn(current);

        assertThatThrownBy(() -> service.consume(
                new RefreshTokenDomainService.ConsumeCommand("hash", now)))
                .isInstanceOfSatisfying(BizException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(AuthErrorCode.AUTH_REFRESH_TOKEN_INVALID));

        ArgumentCaptor<TokenDomainService.RevokeFamilyCommand> captor =
                ArgumentCaptor.forClass(TokenDomainService.RevokeFamilyCommand.class);
        verify(tokenService).revokeFamily(captor.capture());
        assertThat(captor.getValue().getFamilyId()).isEqualTo("family-1");
        assertThat(captor.getValue().getReason()).isEqualTo(RevokeReason.REUSE_DETECTED);
    }

    @Test
    void unavailableAccountInvalidatesSubjectAccessAndRefreshTokens() {
        AuthToken current = token("family-2", "jti-2");
        AuthUser user = new AuthUser();
        user.setId(7L);
        user.setStatus(UserStatus.DISABLED);
        when(tokenService.findByHashAndType(any())).thenReturn(current);
        when(userService.findById(7L)).thenReturn(user);

        assertThatThrownBy(() -> service.consume(
                new RefreshTokenDomainService.ConsumeCommand("hash", now)))
                .isInstanceOfSatisfying(BizException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(AuthErrorCode.AUTH_ACCOUNT_UNAVAILABLE));

        ArgumentCaptor<TokenDomainService.RevokeSubjectCommand> captor =
                ArgumentCaptor.forClass(TokenDomainService.RevokeSubjectCommand.class);
        verify(tokenService).revokeAccessBySubject(captor.capture());
        verify(tokenService).revokeRefreshBySubject(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(command -> {
            assertThat(command.getSubjectType()).isEqualTo(SubjectType.USER);
            assertThat(command.getSubjectId()).isEqualTo(7L);
            assertThat(command.getReason()).isEqualTo(RevokeReason.ACCOUNT_UNAVAILABLE);
        });
    }

    private AuthToken token(String familyId, String jti) {
        AuthToken token = new AuthToken();
        token.setId(10L);
        token.setTokenType(TokenType.REFRESH);
        token.setJti(jti);
        token.setFamilyId(familyId);
        token.setSubjectType(SubjectType.USER);
        token.setSubjectId(7L);
        token.setStatus(TokenStatus.ACTIVE);
        token.setExpiresAt(now.plusDays(1));
        return token;
    }
}
