package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.role.AuthRole;
import com.lods.authentication.domain.model.token.RevokeReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RolePermissionAdministrationDomainServiceTest {

    @Mock
    private RoleDomainService roleService;

    @Mock
    private PermissionPointDomainService permissionPointService;

    @Mock
    private RolePermissionDomainService rolePermissionService;

    @Mock
    private TokenDomainService tokenService;

    @Test
    void rolePermissionUpdateRevokesRoleAccessTokens() {
        AuthRole role = new AuthRole();
        role.setId(9L);
        role.setRoleCode("ANSWERER");
        when(roleService.requireByCode("ANSWERER")).thenReturn(role);
        RolePermissionAdministrationDomainService service =
                new RolePermissionAdministrationDomainService(
                        roleService, permissionPointService, rolePermissionService, tokenService);

        service.updateRolePermissions(
                new RolePermissionAdministrationDomainService.UpdateRolePermissionsCommand(
                        "ANSWERER", List.of("GAME_PLAY")));

        verify(permissionPointService).requireAllExist(anyList());
        verify(rolePermissionService).replaceOwn(any());
        verify(rolePermissionService).bumpPermissionVersionByRole("ANSWERER");
        ArgumentCaptor<TokenDomainService.RevokeAccessRoleCommand> captor =
                ArgumentCaptor.forClass(TokenDomainService.RevokeAccessRoleCommand.class);
        verify(tokenService).revokeAccessByRole(captor.capture());
        assertThat(captor.getValue().getRoleCode()).isEqualTo("ANSWERER");
        assertThat(captor.getValue().getReason()).isEqualTo(RevokeReason.PERMISSION_CHANGED);
    }
}
