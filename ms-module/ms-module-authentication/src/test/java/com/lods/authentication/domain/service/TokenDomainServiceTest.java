package com.lods.authentication.domain.service;

import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.port.BearerSessionCache;
import com.lods.authentication.infrastructure.model.token.TokenRevokeAccessCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeAccessFamilyCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeAccessRoleCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeFamilyCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeSubjectCriteria;
import com.lods.authentication.infrastructure.repo.TokenRepository;
import com.lods.types.error.ProjectException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenDomainServiceTest {

    @Mock
    private TokenRepository tokenRepository;

    @Mock
    private RepoAssembler repoAssembler;

    @Mock
    private BearerSessionCache bearerSessionCache;

    private TokenDomainService service;
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 24, 10, 0);

    @BeforeEach
    void setUp() {
        service = new TokenDomainService(tokenRepository, repoAssembler, bearerSessionCache);
    }

    @Test
    void logoutRevokesAccessAndDeletesBearerKey() {
        when(tokenRepository.findActiveAccessTokenHashesByJti("jti-1"))
                .thenReturn(List.of("hash-1"));

        service.revokeAccess(new TokenDomainService.RevokeAccessCommand(
                "jti-1", RevokeReason.LOGOUT, now));

        verify(tokenRepository).revokeAccess(any(TokenRevokeAccessCriteria.class));
        verify(bearerSessionCache).deleteAll(List.of("hash-1"));
    }

    @Test
    void refreshRotationRevokesFamilyAccessAndDeletesBearerKey() {
        when(tokenRepository.findActiveAccessTokenHashesByFamily("family-1"))
                .thenReturn(List.of("hash-2"));

        service.revokeAccessByFamily(new TokenDomainService.RevokeAccessFamilyCommand(
                "family-1", RevokeReason.REFRESH_ROTATED, now));

        ArgumentCaptor<TokenRevokeAccessFamilyCriteria> captor =
                ArgumentCaptor.forClass(TokenRevokeAccessFamilyCriteria.class);
        verify(tokenRepository).revokeAccessByFamily(captor.capture());
        assertThat(captor.getValue().getFamilyId()).isEqualTo("family-1");
        assertThat(captor.getValue().getReason()).isEqualTo(RevokeReason.REFRESH_ROTATED);
        verify(bearerSessionCache).deleteAll(List.of("hash-2"));
    }

    @Test
    void familyRevocationRevokesAccessTokensAndDeletesBearerKeys() {
        when(tokenRepository.findActiveAccessTokenHashesByFamily("family-2"))
                .thenReturn(List.of("hash-3"));

        service.revokeFamily(new TokenDomainService.RevokeFamilyCommand(
                "family-2", RevokeReason.REUSE_DETECTED, now));

        ArgumentCaptor<TokenRevokeFamilyCriteria> captor =
                ArgumentCaptor.forClass(TokenRevokeFamilyCriteria.class);
        verify(tokenRepository).revokeFamily(captor.capture());
        assertThat(captor.getValue().getFamilyId()).isEqualTo("family-2");
        verify(bearerSessionCache).deleteAll(List.of("hash-3"));
    }

    @Test
    void subjectInvalidationDeletesAllActiveAccessBearerKeys() {
        when(tokenRepository.findActiveAccessTokenHashesBySubject(SubjectType.USER, 42L))
                .thenReturn(List.of("hash-4", "hash-5"));

        service.revokeAccessBySubject(new TokenDomainService.RevokeSubjectCommand(
                SubjectType.USER, 42L, RevokeReason.PERMISSION_CHANGED, now));

        ArgumentCaptor<TokenRevokeSubjectCriteria> captor =
                ArgumentCaptor.forClass(TokenRevokeSubjectCriteria.class);
        verify(tokenRepository).revokeAccessBySubject(captor.capture());
        assertThat(captor.getValue().getSubjectId()).isEqualTo(42L);
        assertThat(captor.getValue().getReason()).isEqualTo(RevokeReason.PERMISSION_CHANGED);
        verify(bearerSessionCache).deleteAll(List.of("hash-4", "hash-5"));
    }

    @Test
    void rolePermissionInvalidationDeletesRoleAccessBearerKeys() {
        when(tokenRepository.findActiveAccessTokenHashesByRole("ANSWERER"))
                .thenReturn(List.of("hash-6"));

        service.revokeAccessByRole(new TokenDomainService.RevokeAccessRoleCommand(
                "ANSWERER", RevokeReason.PERMISSION_CHANGED, now));

        ArgumentCaptor<TokenRevokeAccessRoleCriteria> captor =
                ArgumentCaptor.forClass(TokenRevokeAccessRoleCriteria.class);
        verify(tokenRepository).revokeAccessByRole(captor.capture());
        assertThat(captor.getValue().getRoleCode()).isEqualTo("ANSWERER");
        verify(bearerSessionCache).deleteAll(List.of("hash-6"));
    }

    @Test
    void cacheDeleteFailureIsNotReportedAsSuccess() {
        when(tokenRepository.findActiveAccessTokenHashesByJti("jti-2"))
                .thenReturn(List.of("hash-fail"));
        doThrow(new IllegalStateException("redis down"))
                .when(bearerSessionCache).deleteAll(List.of("hash-fail"));

        assertThatThrownBy(() -> service.revokeAccess(
                new TokenDomainService.RevokeAccessCommand(
                        "jti-2", RevokeReason.LOGOUT, now)))
                .isInstanceOfSatisfying(ProjectException.class,
                        exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE));
    }
}
