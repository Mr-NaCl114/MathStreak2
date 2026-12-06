package com.lods.authentication.domain.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.model.AuthPermission;
import com.lods.authentication.infrastructure.repo.AuthPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 权限点（页面资源 + API 能力）：本模块业务与权限点表操作。
 */
@Service
@RequiredArgsConstructor
public class PermissionPointDomainService {

    private static final String TYPE_PAGE = "PAGE";
    private static final String ACTIVE = "ACTIVE";

    private final AuthPermissionMapper permissionMapper;

    public List<AuthPermission> listActive() {
        return permissionMapper.selectList(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getStatus, ACTIVE)
                .orderByAsc(AuthPermission::getPermType)
                .orderByAsc(AuthPermission::getModuleCode)
                .orderByAsc(AuthPermission::getSortOrder)
                .orderByAsc(AuthPermission::getPermissionCode));
    }

    /** 全部页面资源，按展示顺序 */
    public List<AuthPermission> listPages() {
        return permissionMapper.selectList(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getPermType, TYPE_PAGE)
                .eq(AuthPermission::getStatus, ACTIVE)
                .orderByAsc(AuthPermission::getSortOrder)
                .orderByAsc(AuthPermission::getPermissionCode));
    }

    /** 生效权限码中属于页面资源的部分，按展示顺序 */
    public List<AuthPermission> findPagesByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return permissionMapper.selectList(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getPermType, TYPE_PAGE)
                .eq(AuthPermission::getStatus, ACTIVE)
                .in(AuthPermission::getPermissionCode, codes)
                .orderByAsc(AuthPermission::getSortOrder)
                .orderByAsc(AuthPermission::getPermissionCode));
    }

    public AuthPermission findByCode(String code) {
        return permissionMapper.selectOne(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getPermissionCode, code));
    }

    public AuthPermission requireByCode(String code) {
        AuthPermission permission = findByCode(code);
        if (permission == null) {
            throw BizException.badRequest("权限点不存在: " + code);
        }
        return permission;
    }

    public boolean existsByCode(String code) {
        return permissionMapper.selectCount(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getPermissionCode, code)) > 0;
    }

    /** 校验权限编码全部存在 */
    public void requireAllExist(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        Long count = permissionMapper.selectCount(new LambdaQueryWrapper<AuthPermission>()
                .in(AuthPermission::getPermissionCode, codes));
        if (count == null || count != codes.size()) {
            throw BizException.badRequest("包含不存在的权限编码");
        }
    }

    /** 页面标识是否已被其它页面资源占用 */
    public boolean pageKeyTaken(String pageKey, String excludeCode) {
        Long count = permissionMapper.selectCount(new LambdaQueryWrapper<AuthPermission>()
                .eq(AuthPermission::getPermType, TYPE_PAGE)
                .eq(AuthPermission::getPageKey, pageKey)
                .ne(AuthPermission::getPermissionCode, excludeCode));
        return count != null && count > 0;
    }

    public AuthPermission create(AuthPermission permission) {
        permissionMapper.insert(permission);
        return permission;
    }

    public void update(AuthPermission permission) {
        permissionMapper.updateById(permission);
    }

    public void delete(Long id) {
        permissionMapper.deleteById(id);
    }
}
