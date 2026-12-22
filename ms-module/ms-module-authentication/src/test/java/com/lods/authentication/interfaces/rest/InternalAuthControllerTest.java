package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.IntrospectResponse;
import com.lods.util.InternalAuthMaterial;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InternalAuthControllerTest {

    private final SessionApplicationService sessionService =
            mock(SessionApplicationService.class);
    private final InterfaceAssembler assembler =
            Mappers.getMapper(InterfaceAssembler.class);

    @Test
    void returnsExistingSessionSnapshotForValidInternalKey() {
        SessionResult session = new SessionResult();
        session.setSubjectId(42L);
        session.setSubjectType(SubjectType.USER);
        session.setRoleCode("ANSWERER");
        session.setPermissionVersion(7);
        session.setJti("jti");
        session.setDisplayName("答题人");
        session.setPermissions(Set.of("AI_SOLUTION_USE", "GAME_PLAY"));
        when(sessionService.verify(new SessionApplicationService.AccessTokenCommand("access-token")))
                .thenReturn(session);
        InternalAuthController controller = new InternalAuthController(sessionService, assembler);

        IntrospectResponse response = controller
                .introspect(InternalAuthMaterial.internalAuthKey(), "Bearer access-token")
                .getData();

        assertThat(response.getSubjectId()).isEqualTo(42L);
        assertThat(response.getSubjectType()).isEqualTo(SubjectType.USER);
        assertThat(response.getRoleCode()).isEqualTo("ANSWERER");
        assertThat(response.getPermissionVersion()).isEqualTo(7);
        assertThat(response.getPermissions()).containsExactlyInAnyOrder(
                "AI_SOLUTION_USE", "GAME_PLAY");
        verify(sessionService).verify(
                new SessionApplicationService.AccessTokenCommand("access-token"));
    }

    @Test
    void rejectsWrongInternalKeyBeforeVerifyingToken() {
        InternalAuthController controller = new InternalAuthController(sessionService, assembler);

        assertThatThrownBy(() -> controller.introspect("wrong-secret", "Bearer access-token"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.getHttpStatus()).isEqualTo(401));
        verifyNoInteractions(sessionService);
    }

    @Test
    void rejectsMissingBearerBeforeVerifyingSession() {
        InternalAuthController controller = new InternalAuthController(sessionService, assembler);

        assertThatThrownBy(() -> controller.introspect(
                InternalAuthMaterial.internalAuthKey(), ""))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.getHttpStatus()).isEqualTo(401));
        verifyNoInteractions(sessionService);
    }
}
