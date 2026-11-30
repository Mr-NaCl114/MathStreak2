package com.lods.authentication.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.*;
import com.lods.authentication.infrastructure.security.AuthContext;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.interfaces.dto.*;
import com.lods.authentication.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PermissionAdminService {

    private static final String SYSTEM_ADMIN = "SYSTEM_ADMIN";

    private final AuthRoleMapper roleMapper;
    private final AuthPermissionMapper permissionMapper;
    private final AuthUserMapper userMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final UserQueryMapper userQueryMapper;
    private final SecurityLogMapper securityLogMapper;

    public PermissionAdminService(AuthRoleMapper roleMapper,
                                  AuthPermissionMapper permissionMapper,
                                  AuthUserMapper userMapper,
                                  RolePermissionMapper rolePermissionMapper,
                                  UserPermissionMapper userPermissionMapper,
                                  UserQueryMapper userQueryMapper,
                                  SecurityLogMapper securityLogMapper) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userMapper = userMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.userPermissionMapper = userPermissionMapper;
        this.userQueryMapper = userQueryMapper;
        this.securityLogMapper = securityLogMapper;
    }

    public List<RoleResponse> listRoles() {
        List<AuthRole> roles = roleMapper.selectList(new LambdaQueryWrapper<AuthRole>()
                .orderByDesc(AuthRole::getRoleLevel));
        List<RoleResponse> result = new ArrayList<>(roles.size());
        for (AuthRole role : roles) {
            RoleResponse item = new RoleResponse();
            item.setId(role.getId());
            item.setRoleCode(role.getRoleCode());
            item.setRoleName(role.getRoleName());
            item.setRoleLevel(role.getRoleLevel());
            item.setDescription(role.getDescription());
            result.add(item);
        }
        return result;
    }

    public List<PermissionResponse> listPermissions() {
        List<AuthPermission> permissions = permissionMapper.selectList(
                new LambdaQueryWrapper<AuthPermission>()
                        .eq(AuthPermission::getStatus, "ACTIVE")
                        .orderByAsc(AuthPermission::getModuleCode)
                        .orderByAsc(AuthPermission::getPermissionCode));
        List<PermissionResponse> result = new ArrayList<>(permissions.size());
        for (AuthPermission permission : permissions) {
            PermissionResponse item = new PermissionResponse();
            item.setCode(permission.getPermissionCode());
            item.setName(permission.getPermissionName());
            item.setModule(permission.getModuleCode());
            item.setRiskLevel(permission.getRiskLevel());
            item.setRequiresApproval(permission.getRequiresApproval() != null
                    && permission.getRequiresApproval() == 1);
            result.add(item);
        }
        return result;
    }

    public RolePermissionResponse getRolePermissions(String roleCode) {
        requireRole(roleCode);
        RolePermissionResponse response = new RolePermissionResponse();
        response.setRoleCode(roleCode);
        response.setOwn(rolePermissionMapper.selectOwnByRole(roleCode));
        response.setEffective(rolePermissionMapper.selectEffectiveByRole(roleCode));
        return response;
    }

    /** 覆盖式更新角色自身权限，并使该角色下所有用户旧令牌失效 */
    @Transactional
    public void updateRolePermissions(String roleCode, List<String> permissionCodes) {
        AuthRole role = requireRole(roleCode);
        if (SYSTEM_ADMIN.equals(roleCode)) {
            throw BizException.conflict("系统管理员权限由内置规则固定，不允许在此修改");
        }

        List<String> distinct = distinct(permissionCodes);
        validatePermissionCodes(distinct);

        rolePermissionMapper.deleteByRole(roleCode);
        if (!distinct.isEmpty()) {
            rolePermissionMapper.insertBatch(roleCode, distinct);
        }
        rolePermissionMapper.bumpPermissionVersionByRole(roleCode);

        writeLog("PERMISSION_CHANGED", role.getId(), roleCode,
                "{\"roleCode\":\"" + roleCode + "\",\"count\":" + distinct.size() + "}");
    }

    public UserPageResponse listUsers(String keyword, int pageNo, int pageSize) {
        int safePage = Math.max(pageNo, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = userQueryMapper.countUsers(keyword);
        List<UserSummaryRow> rows = userQueryMapper.selectPage(keyword, (safePage - 1) * safeSize, safeSize);

        List<UserSummaryResponse> items = new ArrayList<>(rows.size());
        for (UserSummaryRow row : rows) {
            UserSummaryResponse item = new UserSummaryResponse();
            item.setId(row.getId());
            item.setUsername(row.getUsername());
            item.setNickname(row.getNickname());
            item.setRoleCode(row.getRoleCode());
            item.setRoleName(row.getRoleName());
            item.setStatus(row.getStatus());
            item.setLastLoginAt(row.getLastLoginAt());
            items.add(item);
        }
        return new UserPageResponse(items, total);
    }

    /** 调整用户角色，禁止操作自己，避免自锁 */
    @Transactional
    public void assignRole(Long userId, AssignRoleRequest request) {
        AuthPrincipal operator = requireOperator();
        if (operator.getSubjectId().equals(userId)) {
            throw BizException.conflict("不能修改自己的角色");
        }

        AuthUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.badRequest("用户不存在");
        }
        AuthRole role = requireRole(request.getRoleCode());
        if (role.getRoleLevel() >= roleLevel(operator.getRoleCode())) {
            throw BizException.forbidden("不能授予不低于自身的角色");
        }

        String previousRole = user.getRoleCode();
        user.setRoleCode(role.getRoleCode());
        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userMapper.updateById(user);

        writeLog("ROLE_CHANGED", userId, user.getUsername(),
                "{\"from\":\"" + previousRole + "\",\"to\":\"" + role.getRoleCode() + "\"}");
    }

    public List<UserPermissionResponse> getUserPermissions(Long userId) {
        requireUser(userId);
        List<UserPermission> overrides = userPermissionMapper.selectList(
                new LambdaQueryWrapper<UserPermission>()
                        .eq(UserPermission::getUserId, userId)
                        .orderByAsc(UserPermission::getPermissionCode));

        List<UserPermissionResponse> result = new ArrayList<>(overrides.size());
        for (UserPermission item : overrides) {
            UserPermissionResponse response = new UserPermissionResponse();
            response.setPermissionCode(item.getPermissionCode());
            response.setEffect(item.getEffect());
            response.setScopeType(item.getScopeType());
            response.setScopeValue(item.getScopeValue());
            response.setExpireAt(item.getExpireAt());
            result.add(response);
        }
        return result;
    }

    /** 覆盖式更新用户级 GRANT / DENY，并提升权限版本 */
    @Transactional
    public void updateUserPermissions(Long userId, UpdateUserPermissionsRequest request) {
        AuthPrincipal operator = requireOperator();
        if (operator.getSubjectId().equals(userId)) {
            throw BizException.conflict("不能修改自己的权限覆盖");
        }
        AuthUser user = requireUser(userId);

        List<UpdateUserPermissionsRequest.Item> items = request.getOverrides() == null
                ? List.of() : request.getOverrides();

        for (UpdateUserPermissionsRequest.Item item : items) {
            if (item.getPermissionCode() == null || item.getPermissionCode().isBlank()) {
                throw BizException.badRequest("权限编码不能为空");
            }
            if (!"GRANT".equalsIgnoreCase(item.getEffect()) && !"DENY".equalsIgnoreCase(item.getEffect())) {
                throw BizException.badRequest("effect 只能是 GRANT 或 DENY");
            }
        }
        validatePermissionCodes(items.stream().map(UpdateUserPermissionsRequest.Item::getPermissionCode).toList());

        userPermissionMapper.delete(new LambdaQueryWrapper<UserPermission>()
                .eq(UserPermission::getUserId, userId));

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Set<String> dedupe = new HashSet<>();
        for (UpdateUserPermissionsRequest.Item item : items) {
            String key = item.getPermissionCode() + "|" + item.getEffect().toUpperCase();
            if (!dedupe.add(key)) {
                continue;
            }
            UserPermission entity = new UserPermission();
            entity.setUserId(userId);
            entity.setPermissionCode(item.getPermissionCode());
            entity.setEffect(item.getEffect().toUpperCase());
            entity.setScopeType(item.getScopeType() == null || item.getScopeType().isBlank()
                    ? "GLOBAL" : item.getScopeType());
            entity.setScopeValue(item.getScopeValue() == null ? "" : item.getScopeValue());
            entity.setGrantedBy(operator.getSubjectId());
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            entity.setVersion(0);
            userPermissionMapper.insert(entity);
        }

        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userMapper.updateById(user);

        writeLog("PERMISSION_CHANGED", userId, user.getUsername(),
                "{\"overrides\":" + items.size() + "}");
    }

    private AuthRole requireRole(String roleCode) {
        AuthRole role = roleMapper.selectOne(new LambdaQueryWrapper<AuthRole>()
                .eq(AuthRole::getRoleCode, roleCode));
        if (role == null) {
            throw BizException.badRequest("角色不存在");
        }
        return role;
    }

    private AuthUser requireUser(Long userId) {
        AuthUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.badRequest("用户不存在");
        }
        return user;
    }

    private AuthPrincipal requireOperator() {
        AuthPrincipal principal = AuthContext.get();
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        return principal;
    }

    private int roleLevel(String roleCode) {
        AuthRole role = roleMapper.selectOne(new LambdaQueryWrapper<AuthRole>()
                .eq(AuthRole::getRoleCode, roleCode));
        return role == null ? 0 : role.getRoleLevel();
    }

    private void validatePermissionCodes(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        Long count = permissionMapper.selectCount(new LambdaQueryWrapper<AuthPermission>()
                .in(AuthPermission::getPermissionCode, codes));
        if (count == null || count != codes.size()) {
            throw BizException.badRequest("包含不存在的权限编码");
        }
    }

    private static List<String> distinct(List<String> source) {
        if (source == null) {
            return List.of();
        }
        return new ArrayList<>(new java.util.LinkedHashSet<>(source));
    }

    private void writeLog(String eventType, Long subjectId, String identifier, String detail) {
        AuthPrincipal operator = AuthContext.get();
        SecurityLog log = new SecurityLog();
        log.setEventType(eventType);
        log.setSubjectType("USER");
        log.setSubjectId(subjectId);
        log.setIdentifier(identifier);
        log.setOperatorId(operator == null ? null : operator.getSubjectId());
        log.setResult("SUCCESS");
        log.setDetail(detail);
        log.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        securityLogMapper.insert(log);
    }
}
