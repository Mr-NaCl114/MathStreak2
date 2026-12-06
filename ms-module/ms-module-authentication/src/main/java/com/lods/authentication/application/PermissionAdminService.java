package com.lods.authentication.application;

import com.lods.authentication.application.assembler.PermissionAssembler;
import com.lods.authentication.application.assembler.RoleAssembler;
import com.lods.authentication.application.assembler.SecurityLogAssembler;
import com.lods.authentication.application.assembler.UserAssembler;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.*;
import com.lods.authentication.domain.service.*;
import com.lods.authentication.infrastructure.security.AuthContext;
import com.lods.authentication.infrastructure.security.AuthPrincipal;
import com.lods.authentication.interfaces.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * 角色、授权、权限点与人员的用例编排：事务边界在本层，表操作与业务规则在 domain，对象转换在 assembler。
 */
@Service
@RequiredArgsConstructor
public class PermissionAdminService {

    private static final String SYSTEM_ADMIN = "SYSTEM_ADMIN";
    private static final String TYPE_PAGE = "PAGE";
    private static final String TYPE_API = "API";

    private final RoleDomainService roleService;
    private final PermissionPointDomainService permissionPointService;
    private final RolePermissionDomainService rolePermissionService;
    private final UserDomainService userService;
    private final UserPermissionDomainService userPermissionService;
    private final SecurityLogDomainService securityLogService;

    private final RoleAssembler roleAssembler;
    private final PermissionAssembler permissionAssembler;
    private final UserAssembler userAssembler;
    private final SecurityLogAssembler securityLogAssembler;

    // =====================================================================
    // 查询
    // =====================================================================

    public List<RoleResponse> listRoles() {
        return roleAssembler.toResponses(roleService.listAll());
    }

    public List<PermissionResponse> listPermissions() {
        return permissionAssembler.toResponses(permissionPointService.listActive());
    }

    /** 页面资源目录，供授权页展示；不含任何 API 能力 */
    public List<PageResponse> listPages() {
        return permissionAssembler.toPages(permissionPointService.listPages());
    }

    public RolePermissionResponse getRolePermissions(String roleCode) {
        roleService.requireByCode(roleCode);
        RolePermissionResponse response = new RolePermissionResponse();
        response.setRoleCode(roleCode);
        response.setOwn(rolePermissionService.ownByRole(roleCode));
        response.setEffective(rolePermissionService.effectiveByRole(roleCode));
        return response;
    }

    // =====================================================================
    // 角色授权
    // =====================================================================

    /** 覆盖式更新角色自身权限，并使该角色下所有用户旧令牌失效 */
    @Transactional
    public void updateRolePermissions(String roleCode, List<String> permissionCodes) {
        AuthRole role = roleService.requireByCode(roleCode);

        List<String> distinct = distinct(permissionCodes);
        permissionPointService.requireAllExist(distinct);

        rolePermissionService.replaceOwn(roleCode, distinct);
        rolePermissionService.bumpPermissionVersionByRole(roleCode);

        writeLog("PERMISSION_CHANGED", role.getId(), roleCode,
                "{\"roleCode\":\"" + roleCode + "\",\"count\":" + distinct.size() + "}");
    }

    // =====================================================================
    // 角色增删改
    // =====================================================================

    @Transactional
    public RoleResponse createRole(RoleSaveRequest request) {
        AuthPrincipal operator = requireOperator();
        String roleCode = requireCode(request.getRoleCode(), "角色编码不能为空");
        int level = requireLevel(request.getRoleLevel(), operator);

        if (roleService.existsByCode(roleCode)) {
            throw BizException.conflict("角色编码已存在: " + roleCode);
        }

        AuthRole role = roleAssembler.toNewRole(request, roleCode, level, utcNow());
        try {
            roleService.create(role);
        } catch (DuplicateKeyException e) {
            throw BizException.conflict("角色编码已被占用（含历史已删除角色）: " + roleCode);
        }

        writeLog("ROLE_CREATED", role.getId(), roleCode,
                "{\"roleCode\":\"" + roleCode + "\",\"roleLevel\":" + level + "}");
        return roleAssembler.toResponse(role);
    }

    /** 内置角色只能改名称、描述与排序；自建角色还可以改等级。角色编码不可改。 */
    @Transactional
    public RoleResponse updateRole(String roleCode, RoleSaveRequest request) {
        AuthPrincipal operator = requireOperator();
        AuthRole role = roleService.requireByCode(roleCode);

        roleAssembler.updateRole(request, role);
        if (!roleService.isBuiltIn(role) && request.getRoleLevel() != null) {
            role.setRoleLevel(requireLevel(request.getRoleLevel(), operator));
        }
        role.setUpdatedAt(utcNow());
        roleService.update(role);

        writeLog("ROLE_UPDATED", role.getId(), roleCode, "{\"roleCode\":\"" + roleCode + "\"}");
        return roleAssembler.toResponse(role);
    }

    /** 批量删除角色。整批校验：内置角色不可删，仍有用户的角色不可删。 */
    @Transactional
    public void deleteRoles(List<String> roleCodes) {
        List<String> codes = distinct(roleCodes);
        if (codes.isEmpty()) {
            throw BizException.badRequest("角色编码列表不能为空");
        }

        List<AuthRole> roles = new ArrayList<>(codes.size());
        for (String code : codes) {
            roles.add(roleService.requireByCode(code));
        }

        List<String> builtIn = roles.stream()
                .filter(roleService::isBuiltIn)
                .map(AuthRole::getRoleCode)
                .toList();
        if (!builtIn.isEmpty()) {
            throw BizException.conflict("内置角色不可删除: " + String.join(", ", builtIn));
        }

        List<String> inUse = userService.roleCodesInUse(codes);
        if (!inUse.isEmpty()) {
            throw BizException.conflict("以下角色仍有用户，请先转移后再删除: " + String.join(", ", inUse));
        }

        for (AuthRole role : roles) {
            rolePermissionService.deleteByRole(role.getRoleCode());
            roleService.delete(role.getId());
            writeLog("ROLE_DELETED", role.getId(), role.getRoleCode(),
                    "{\"roleCode\":\"" + role.getRoleCode() + "\"}");
        }
    }

    // =====================================================================
    // 权限点增删改
    // =====================================================================

    @Transactional
    public PermissionResponse createPermission(PermissionSaveRequest request) {
        String code = requireCode(request.getCode(), "权限编码不能为空");
        if (permissionPointService.existsByCode(code)) {
            throw BizException.conflict("权限编码已存在: " + code);
        }

        Resolved resolved = resolve(request, null, code);
        AuthPermission permission = permissionAssembler.toNewPermission(
                request, code, resolved.type(), resolved.pageKey(), resolved.module(),
                resolved.action(), resolved.riskLevel(), utcNow());
        try {
            permissionPointService.create(permission);
        } catch (DuplicateKeyException e) {
            throw BizException.conflict("权限编码已被占用（含历史已删除权限点）: " + code);
        }

        writeLog("PERMISSION_POINT_CREATED", permission.getId(), code,
                "{\"code\":\"" + code + "\",\"type\":\"" + permission.getPermType() + "\"}");
        return permissionAssembler.toResponse(permission);
    }

    /** 权限编码不可改；类型可在 PAGE 与 API 之间调整。 */
    @Transactional
    public PermissionResponse updatePermission(String code, PermissionSaveRequest request) {
        AuthPermission permission = permissionPointService.requireByCode(code);
        Resolved resolved = resolve(request, permission.getPermType(), code);

        permissionAssembler.updatePermission(request, resolved.type(), resolved.pageKey(),
                resolved.module(), resolved.action(), resolved.riskLevel(), utcNow(), permission);
        permissionPointService.update(permission);

        writeLog("PERMISSION_POINT_UPDATED", permission.getId(), code,
                "{\"code\":\"" + code + "\",\"type\":\"" + permission.getPermType() + "\"}");
        return permissionAssembler.toResponse(permission);
    }

    /** 批量删除权限点。整批校验：仍被角色授权的权限点不可删，需先解除授权。 */
    @Transactional
    public void deletePermissions(List<String> codes) {
        List<String> targets = distinct(codes);
        if (targets.isEmpty()) {
            throw BizException.badRequest("权限编码列表不能为空");
        }
        for (String code : targets) {
            permissionPointService.requireByCode(code);
        }

        List<String> roles = rolePermissionService.rolesByPermissionCodes(targets);
        if (!roles.isEmpty()) {
            throw BizException.conflict("以下权限点仍被角色授权，请先解除授权: " + String.join(", ", roles));
        }

        for (String code : targets) {
            AuthPermission permission = permissionPointService.requireByCode(code);
            permissionPointService.delete(permission.getId());
            writeLog("PERMISSION_POINT_DELETED", permission.getId(), code, "{\"code\":\"" + code + "\"}");
        }
    }

    // =====================================================================
    // 人员
    // =====================================================================

    public UserPageResponse listUsers(String keyword, int pageNo, int pageSize) {
        int safePage = Math.max(pageNo, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = userService.countUsers(keyword);
        List<UserSummaryRow> rows = userService.pageUsers(keyword, (safePage - 1) * safeSize, safeSize);
        return new UserPageResponse(userAssembler.toSummaries(rows), total);
    }

    /** 调整用户角色，禁止操作自己，避免自锁；系统管理员至少保留一个账户 */
    @Transactional
    public void assignRole(Long userId, AssignRoleRequest request) {
        AuthPrincipal operator = requireOperator();
        if (operator.getSubjectId().equals(userId)) {
            throw BizException.conflict("不能修改自己的角色");
        }

        AuthUser user = userService.requireById(userId);
        AuthRole role = roleService.requireByCode(request.getRoleCode());
        if (role.getRoleLevel() >= roleService.levelOf(operator.getRoleCode())) {
            throw BizException.forbidden("不能授予不低于自身的角色");
        }
        if (SYSTEM_ADMIN.equals(user.getRoleCode()) && !SYSTEM_ADMIN.equals(role.getRoleCode())
                && userService.countByRole(SYSTEM_ADMIN, userId) == 0) {
            throw BizException.conflict("必须保留至少一个系统管理员账户");
        }

        String previousRole = user.getRoleCode();
        user.setRoleCode(role.getRoleCode());
        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userService.update(user);

        writeLog("ROLE_CHANGED", userId, user.getUsername(),
                "{\"from\":\"" + previousRole + "\",\"to\":\"" + role.getRoleCode() + "\"}");
    }

    public List<UserPermissionResponse> getUserPermissions(Long userId) {
        userService.requireById(userId);
        return userAssembler.toResponses(userPermissionService.listByUser(userId));
    }

    /** 覆盖式更新用户级 GRANT / DENY，并提升权限版本 */
    @Transactional
    public void updateUserPermissions(Long userId, UpdateUserPermissionsRequest request) {
        AuthPrincipal operator = requireOperator();
        if (operator.getSubjectId().equals(userId)) {
            throw BizException.conflict("不能修改自己的权限覆盖");
        }
        AuthUser user = userService.requireById(userId);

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
        permissionPointService.requireAllExist(
                items.stream().map(UpdateUserPermissionsRequest.Item::getPermissionCode).toList());

        LocalDateTime now = utcNow();
        Set<String> dedupe = new HashSet<>();
        List<UserPermission> entities = new ArrayList<>();
        for (UpdateUserPermissionsRequest.Item item : items) {
            String effect = item.getEffect().toUpperCase();
            if (!dedupe.add(item.getPermissionCode() + "|" + effect)) {
                continue;
            }
            entities.add(userAssembler.toNewUserPermission(
                    item, userId, effect,
                    item.getScopeType() == null || item.getScopeType().isBlank() ? "GLOBAL" : item.getScopeType(),
                    item.getScopeValue() == null ? "" : item.getScopeValue(),
                    operator.getSubjectId(), now));
        }
        userPermissionService.replaceAll(userId, entities);

        user.setPermissionVersion(user.getPermissionVersion() + 1);
        userService.update(user);

        writeLog("PERMISSION_CHANGED", userId, user.getUsername(),
                "{\"overrides\":" + items.size() + "}");
    }

    // =====================================================================
    // 内部工具
    // =====================================================================

    /** 类型相关的取值归一：页面资源必须有页面标识，接口能力必须有模块与动作 */
    private Resolved resolve(PermissionSaveRequest request, String currentType, String code) {
        String type = request.getType() == null || request.getType().isBlank()
                ? currentType : request.getType().toUpperCase();
        if (!TYPE_PAGE.equals(type) && !TYPE_API.equals(type)) {
            throw BizException.badRequest("类型只能是 PAGE 或 API");
        }
        String riskLevel = request.getRiskLevel() == null || request.getRiskLevel().isBlank()
                ? "LOW" : request.getRiskLevel().trim().toUpperCase();

        if (TYPE_PAGE.equals(type)) {
            String pageKey = request.getPageKey() == null ? "" : request.getPageKey().trim();
            if (pageKey.isEmpty()) {
                throw BizException.badRequest("页面类型的权限点必须填写页面标识");
            }
            if (permissionPointService.pageKeyTaken(pageKey, code)) {
                throw BizException.conflict("页面标识已被占用: " + pageKey);
            }
            return new Resolved(type, pageKey,
                    blankTo(request.getModule(), "PAGE"), blankTo(request.getAction(), "VIEW"), riskLevel);
        }

        if (request.getModule() == null || request.getModule().isBlank()
                || request.getAction() == null || request.getAction().isBlank()) {
            throw BizException.badRequest("接口类型的权限点必须填写所属模块与动作");
        }
        return new Resolved(type, null,
                request.getModule().trim().toUpperCase(), request.getAction().trim().toUpperCase(), riskLevel);
    }

    private record Resolved(String type, String pageKey, String module, String action, String riskLevel) {
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim().toUpperCase();
    }

    private static String requireCode(String code, String message) {
        if (code == null || code.isBlank()) {
            throw BizException.badRequest(message);
        }
        return code.trim().toUpperCase();
    }

    /** 角色等级必须低于操作人，避免造出高于自己的角色 */
    private int requireLevel(Integer level, AuthPrincipal operator) {
        if (level == null) {
            throw BizException.badRequest("自建角色必须指定角色等级");
        }
        int operatorLevel = roleService.levelOf(operator.getRoleCode());
        if (level >= operatorLevel) {
            throw BizException.forbidden("角色等级必须低于当前身份等级 " + operatorLevel);
        }
        return level;
    }

    private AuthPrincipal requireOperator() {
        AuthPrincipal principal = AuthContext.get();
        if (principal == null) {
            throw BizException.unauthorized("未认证");
        }
        return principal;
    }

    private static List<String> distinct(List<String> source) {
        if (source == null) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(source));
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private void writeLog(String eventType, Long subjectId, String identifier, String detail) {
        AuthPrincipal operator = AuthContext.get();
        securityLogService.append(securityLogAssembler.toLog(
                eventType, "USER", subjectId, identifier,
                operator == null ? null : operator.getSubjectId(),
                "SUCCESS", null, detail, null, null, utcNow()));
    }
}
