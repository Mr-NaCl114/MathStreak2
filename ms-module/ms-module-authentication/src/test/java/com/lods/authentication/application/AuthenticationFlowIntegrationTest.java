package com.lods.authentication.application;

import com.lods.authentication.application.model.auth.IssuedTokensResult;
import com.lods.authentication.application.model.auth.Actor;
import com.lods.authentication.application.service.auth.AuthApplicationService;
import com.lods.authentication.application.service.permission.PermissionAdminService;
import com.lods.authentication.application.service.session.SessionApplicationService;
import com.lods.authentication.application.model.session.SessionResult;
import com.lods.authentication.domain.model.permission.PermissionType;
import com.lods.authentication.domain.model.permission.RiskLevel;
import com.lods.authentication.domain.model.token.SubjectType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 使用本地测试数据库验证登录、令牌落库和会话读取的完整跨层映射。
 */
@SpringBootTest
@Transactional
class AuthenticationFlowIntegrationTest {

    @Autowired
    private AuthApplicationService authService;

    @Autowired
    private SessionApplicationService sessionService;

    @Autowired
    private PermissionAdminService permissionAdminService;

    @Test
    void adminLoginAndSessionVerificationRoundTrip() {
        IssuedTokensResult issued = authService.login(new AuthApplicationService.LoginCommand(
                "admin", "admin", "127.0.0.1", "authentication-integration-test"));
        SessionResult session = sessionService.verify(
                new SessionApplicationService.AccessTokenCommand(issued.getAccessToken()));

        assertThat(issued.getAccessToken()).hasSize(43);
        assertThat(issued.getRefreshToken()).hasSize(43);
        assertThat(session.getSubjectType()).isEqualTo(SubjectType.USER);
        assertThat(session.getRoleCode()).isEqualTo("SYSTEM_ADMIN");
        assertThat(session.getPermissions()).isNotEmpty();

        IssuedTokensResult guestTokens = authService.guest(
                new AuthApplicationService.GuestCommand("127.0.0.1", "guest-integration-test"));
        SessionResult guestSession = sessionService.verify(
                new SessionApplicationService.AccessTokenCommand(guestTokens.getAccessToken()));
        assertThat(guestSession.getSubjectType()).isEqualTo(SubjectType.GUEST);
        assertThat(guestSession.getDisplayName()).isEqualTo("游客");

        Actor actor = new Actor(session.getSubjectId(), session.getSubjectType(),
                session.getRoleCode(), session.getPermissionVersion(), session.getJti(),
                session.getDisplayName(), session.getPermissions());
        assertThat(authService.me(new AuthApplicationService.MeQuery(actor))
                .getPages()).isNotEmpty();
        assertThat(permissionAdminService.listUsers(
                new PermissionAdminService.ListUsersQuery(null, 1, 20)).getTotal())
                .isPositive();
        assertThat(permissionAdminService.getUserPermissions(session.getSubjectId()))
                .isNotNull();

        String suffix = Long.toString(System.nanoTime(), 36).toUpperCase();
        var role = permissionAdminService.createRole(new PermissionAdminService.CreateRoleCommand(
                "AUTH_TEST_ROLE_" + suffix, "分层测试角色", 1, "temporary", 0, actor));
        assertThat(permissionAdminService.getRolePermissions(role.getRoleCode()).getOwn()).isEmpty();
        permissionAdminService.deleteRoles(new PermissionAdminService.DeleteRolesCommand(
                List.of(role.getRoleCode()), actor));

        var permission = permissionAdminService.createPermission(
                new PermissionAdminService.CreatePermissionCommand(
                        "AUTH_TEST_" + suffix, "分层测试权限", PermissionType.API,
                        "AUTH", "TEST", RiskLevel.LOW, false, null, 0,
                        "temporary", actor));
        assertThat(permission.getCode()).startsWith("AUTH_TEST_");
        permissionAdminService.deletePermissions(
                new PermissionAdminService.DeletePermissionsCommand(
                        List.of(permission.getCode()), actor));
    }
}
