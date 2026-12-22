package com.lods.gateway.domain.service;

import com.lods.gateway.domain.model.authorization.AiPermissionCommand;

import com.lods.gateway.domain.assembler.AiPermissionDomainAssembler;
import com.lods.gateway.domain.model.authorization.AuthenticatedPrincipal;
import com.lods.gateway.error.GatewayErrorCode;
import com.lods.gateway.model.SubjectType;
import com.lods.types.error.ProjectException;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiPermissionPolicyTest {

    private final AiPermissionPolicy policy = new AiPermissionPolicy(
            Mappers.getMapper(AiPermissionDomainAssembler.class));

    @Test
    void mapsAdminRoutesToConfigManagement() {
        assertThat(policy.requiredPermissions("/api/ai/admin"))
                .containsExactly(AiPermissionPolicy.AI_CONFIG_MANAGE);
        assertThat(policy.requiredPermissions("/api/ai/admin/prompts/1"))
                .containsExactly(AiPermissionPolicy.AI_CONFIG_MANAGE);
    }

    @Test
    void mapsOtherAiRoutesToSolutionUse() {
        assertThat(policy.requiredPermissions("/api/ai"))
                .containsExactly(AiPermissionPolicy.AI_SOLUTION_USE);
        assertThat(policy.requiredPermissions("/api/ai/solutions/stream"))
                .containsExactly(AiPermissionPolicy.AI_SOLUTION_USE);
        assertThat(policy.requiredPermissions("/api/ai/usage"))
                .containsExactly(AiPermissionPolicy.AI_SOLUTION_USE);
    }

    @Test
    void rejectsNonAiPaths() {
        assertThatThrownBy(() -> policy.requiredPermissions("/api/game/state"))
                .isInstanceOf(ProjectException.class)
                .extracting(error -> ((ProjectException) error).getErrorCode())
                .isEqualTo(GatewayErrorCode.GATEWAY_AI_ROUTE_INVALID);
    }

    @Test
    void authorizesPrincipalWithRequiredPermission() {
        AiPermissionCommand command = new AiPermissionCommand(
                "/api/ai/admin/providers",
                new AuthenticatedPrincipal(
                        42L,
                        SubjectType.USER,
                        "SYSTEM_ADMIN",
                        7,
                        Set.of(AiPermissionPolicy.AI_CONFIG_MANAGE)));

        assertThat(policy.authorize(command).getRequiredPermissions())
                .containsExactly(AiPermissionPolicy.AI_CONFIG_MANAGE);
    }

    @Test
    void rejectsPrincipalWithoutRequiredPermission() {
        AiPermissionCommand command = new AiPermissionCommand(
                "/api/ai/admin/providers",
                new AuthenticatedPrincipal(
                        42L,
                        SubjectType.USER,
                        "ANSWERER",
                        7,
                        Set.of(AiPermissionPolicy.AI_SOLUTION_USE)));

        assertThatThrownBy(() -> policy.authorize(command))
                .isInstanceOf(ProjectException.class)
                .extracting(error -> ((ProjectException) error).getErrorCode())
                .isEqualTo(GatewayErrorCode.GATEWAY_AI_PERMISSION_DENIED);
    }
}
