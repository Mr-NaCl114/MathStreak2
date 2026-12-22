package com.lods.authentication.assembler;

import com.lods.authentication.application.assembler.DomainAssembler;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.model.permission.AuthPermissionRow;
import com.lods.authentication.infrastructure.model.token.AuthTokenRow;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.authentication.interfaces.model.auth.AuthInputs;
import com.lods.authentication.interfaces.model.auth.IntrospectResponse;
import com.lods.authentication.interfaces.model.auth.WebActor;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AssemblerCompatibilityTest {

    private final RepoModelAssembler repoAssembler = Mappers.getMapper(RepoModelAssembler.class);
    private final RepoAssembler domainRepoAssembler = Mappers.getMapper(RepoAssembler.class);
    private final DomainAssembler domainAssembler = Mappers.getMapper(DomainAssembler.class);
    private final InterfaceAssembler interfaceAssembler = Mappers.getMapper(InterfaceAssembler.class);

    @Test
    void preservesDatabaseRowAndRecordFields() {
        AuthPermissionRow row = new AuthPermissionRow();
        row.setId(10L);
        row.setPermissionCode("PAGE_HOME");
        row.setPermType(PermissionType.PAGE);
        row.setPageKey("home");
        row.setRequiresApproval(1);
        row.setStatus(com.lods.authentication.domain.model.permission.PermissionStatus.ACTIVE);

        var record = repoAssembler.toRecord(row);
        var roundTrip = repoAssembler.toRow(record);

        assertThat(roundTrip.getPermissionCode()).isEqualTo("PAGE_HOME");
        assertThat(roundTrip.getPageKey()).isEqualTo("home");
        assertThat(roundTrip.getRequiresApproval()).isEqualTo(1);
    }

    @Test
    void preservesDomainTokenWhenCrossingRepositoryBoundary() {
        AuthToken token = new AuthToken();
        token.setId(99L);
        token.setTokenType(TokenType.REFRESH);
        token.setJti("jti-99");
        token.setFamilyId("family-1");
        token.setStatus(TokenStatus.ACTIVE);

        AuthToken roundTrip = domainRepoAssembler.toModel(domainRepoAssembler.toRecord(token));

        assertThat(roundTrip.getTokenType()).isEqualTo(TokenType.REFRESH);
        assertThat(roundTrip.getJti()).isEqualTo("jti-99");
        assertThat(roundTrip.getFamilyId()).isEqualTo("family-1");
    }

    @Test
    void mapsPermissionContractWithoutLosingApiFields() {
        AuthPermission permission = new AuthPermission();
        permission.setPermissionCode("USER_VIEW");
        permission.setPermissionName("查看用户");
        permission.setPermType(PermissionType.API);
        permission.setModuleCode("USER");
        permission.setRequiresApproval(0);

        var result = domainAssembler.toResult(permission);

        assertThat(result.getCode()).isEqualTo("USER_VIEW");
        assertThat(result.getModule()).isEqualTo("USER");
        assertThat(result.getType()).isEqualTo(PermissionType.API);
        assertThat(result.isRequiresApproval()).isFalse();
    }

    @Test
    void mapsWebInputsAndIntrospectionSnapshot() {
        WebActor actor = new WebActor(7L, SubjectType.USER, "SYSTEM_ADMIN",
                3, "jti", "管理员", Set.of("USER_VIEW"));
        AuthInputs.Authenticated input = new AuthInputs.Authenticated(actor);

        var command = interfaceAssembler.toMeQuery(input);
        SessionResult session = new SessionResult();
        session.setSubjectId(7L);
        session.setSubjectType(SubjectType.USER);
        session.setRoleCode("SYSTEM_ADMIN");
        session.setPermissionVersion(3);
        session.setPermissions(Set.of("USER_VIEW"));
        IntrospectResponse response = interfaceAssembler.toIntrospectResponse(session);

        assertThat(command.getActor().getSubjectId()).isEqualTo(7L);
        assertThat(response.getPermissions()).containsExactly("USER_VIEW");
        assertThat(interfaceAssembler.toActor(actor).getRoleCode()).isEqualTo("SYSTEM_ADMIN");
    }
}
