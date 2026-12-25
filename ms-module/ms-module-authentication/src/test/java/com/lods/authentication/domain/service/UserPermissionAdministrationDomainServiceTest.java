package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.user.AuthUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserPermissionAdministrationDomainServiceTest {

    @Mock
    private UserDomainService userService;

    @Mock
    private UserPermissionDomainService userPermissionService;

    @Mock
    private PermissionPointDomainService permissionPointService;

    @Mock
    private TokenDomainService tokenService;

    @Test
    void permissionVersionChangeRevokesSubjectAccessTokens() {
        AuthUser user = new AuthUser();
        user.setId(8L);
        user.setPermissionVersion(2);
        when(userService.requireById(8L)).thenReturn(user);
        UserPermissionAdministrationDomainService service =
                new UserPermissionAdministrationDomainService(
                        userService, userPermissionService, permissionPointService, tokenService);

        service.updateUserPermissions(
                new UserPermissionAdministrationDomainService.UpdateUserPermissionsCommand(
                        8L, 1L, List.of(), LocalDateTime.of(2026, 12, 24, 10, 0)));

        assertThat(user.getPermissionVersion()).isEqualTo(3);
        verify(userPermissionService).replaceAll(any());
        ArgumentCaptor<TokenDomainService.RevokeSubjectCommand> captor =
                ArgumentCaptor.forClass(TokenDomainService.RevokeSubjectCommand.class);
        verify(tokenService).revokeAccessBySubject(captor.capture());
        assertThat(captor.getValue().getSubjectType()).isEqualTo(SubjectType.USER);
        assertThat(captor.getValue().getSubjectId()).isEqualTo(8L);
        assertThat(captor.getValue().getReason()).isEqualTo(RevokeReason.PERMISSION_CHANGED);
    }
}
