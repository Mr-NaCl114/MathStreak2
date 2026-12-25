package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.user.UserPermission;
import com.lods.authentication.domain.model.user.UserSummary;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 人员与用户级授权管理原子规则：分页边界、自操作保护、覆盖去重和权限版本推进。
 * 核心跳转：PermissionAdminService -> {@link UserPermissionAdministrationDomainService} -> User/UserPermission 领域服务。
 */
@Service
@RequiredArgsConstructor
public class UserPermissionAdministrationDomainService {

    private final UserDomainService userService;
    private final UserPermissionDomainService userPermissionService;
    private final PermissionPointDomainService permissionPointService;
    private final TokenDomainService tokenService;

    public UserPageResult listUsers(ListUsersQuery query) {
        int safePage = Math.max(query.getPageNo(), 1);
        int safeSize = Math.min(Math.max(query.getPageSize(), 1), 100);
        long total = userService.countUsers(query.getKeyword());
        List<UserSummary> items = userService.pageUsers(new UserDomainService.PageUsersCommand(
                query.getKeyword(), (safePage - 1) * safeSize, safeSize));
        return new UserPageResult(items, total);
    }

    public List<UserPermission> getUserPermissions(Long userId) {
        userService.requireById(userId);
        return userPermissionService.listByUser(userId);
    }

    public UpdateUserPermissionsResult updateUserPermissions(
            UpdateUserPermissionsCommand command) {
        if (command.getOperatorId().equals(command.getUserId())) {
            throw new BizException(AuthErrorCode.AUTH_SELF_PERMISSION_CHANGE);
        }
        AuthUser user = userService.requireById(command.getUserId());
        List<UserPermissionItem> items = command.getOverrides() == null
                ? List.of() : command.getOverrides();
        for (UserPermissionItem item : items) {
            if (item.getPermissionCode() == null || item.getPermissionCode().isBlank()) {
                throw new BizException(AuthErrorCode.AUTH_PERMISSION_CODE_REQUIRED);
            }
            if (item.getEffect() == null) {
                throw new BizException(AuthErrorCode.AUTH_GRANT_EFFECT_REQUIRED);
            }
        }
        permissionPointService.requireAllExist(items.stream()
                .map(UserPermissionItem::getPermissionCode)
                .distinct()
                .toList());

        Set<String> dedupe = new HashSet<>();
        List<UserPermission> entities = new ArrayList<>();
        for (UserPermissionItem item : items) {
            if (!dedupe.add(item.getPermissionCode() + "|" + item.getEffect().name())) {
                continue;
            }
            UserPermission entity = new UserPermission();
            entity.setUserId(command.getUserId());
            entity.setPermissionCode(item.getPermissionCode());
            entity.setEffect(item.getEffect());
            entity.setScopeType(item.getScopeType() == null
                    ? PermissionScopeType.GLOBAL : item.getScopeType());
            entity.setScopeValue(item.getScopeValue() == null ? "" : item.getScopeValue());
            entity.setGrantedBy(command.getOperatorId());
            entity.setCreatedAt(command.getNow());
            entity.setUpdatedAt(command.getNow());
            entity.setVersion(0);
            entities.add(entity);
        }
        userPermissionService.replaceAll(new UserPermissionDomainService.ReplaceCommand(
                command.getUserId(), entities));

        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userService.update(user);
        tokenService.revokeAccessBySubject(new TokenDomainService.RevokeSubjectCommand(
                SubjectType.USER, command.getUserId(), RevokeReason.PERMISSION_CHANGED,
                command.getNow()));
        return new UpdateUserPermissionsResult(user, items);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ListUsersQuery {

        private String keyword;
        private int pageNo;
        private int pageSize;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserPageResult {

        private List<UserSummary> items;
        private long total;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserPermissionItem {

        private String permissionCode;
        private GrantEffect effect;
        private PermissionScopeType scopeType;
        private String scopeValue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateUserPermissionsCommand {

        private Long userId;
        private Long operatorId;
        private List<UserPermissionItem> overrides;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateUserPermissionsResult {

        private AuthUser user;
        private List<UserPermissionItem> requestedItems;
    }
}
