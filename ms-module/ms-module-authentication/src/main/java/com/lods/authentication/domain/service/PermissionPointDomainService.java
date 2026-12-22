package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.permission.AuthPermission;
import com.lods.authentication.infrastructure.model.permission.PageKeyCriteria;
import com.lods.authentication.infrastructure.repo.PermissionRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 权限点（页面资源 + API 能力）：本模块业务与权限点表操作。
 * 核心跳转：AuthApplicationService/PermissionAdminService -> {@link PermissionPointDomainService} -> {@link PermissionRepository}。
 */
@Service
@RequiredArgsConstructor
public class PermissionPointDomainService {

    private final PermissionRepository permissionRepository;
    private final RepoAssembler repoAssembler;

    public List<AuthPermission> listActive() {
        return repoAssembler.toPermissions(permissionRepository.listActive());
    }

    /** 全部页面资源，按展示顺序 */
    public List<AuthPermission> listPages() {
        return repoAssembler.toPermissions(permissionRepository.listPages());
    }

    /** 生效权限码中属于页面资源的部分，按展示顺序 */
    public List<AuthPermission> findPagesByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return repoAssembler.toPermissions(permissionRepository.findPagesByCodes(codes));
    }

    public AuthPermission findByCode(String code) {
        return repoAssembler.toModel(permissionRepository.findByCode(code));
    }

    public AuthPermission requireByCode(String code) {
        AuthPermission permission = findByCode(code);
        if (permission == null) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_NOT_FOUND, code);
        }
        return permission;
    }

    public boolean existsByCode(String code) {
        return permissionRepository.existsByCode(code);
    }

    /** 校验权限编码全部存在 */
    public void requireAllExist(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        if (permissionRepository.countByCodes(codes) != codes.size()) {
            throw new BizException(AuthErrorCode.AUTH_PERMISSION_CODES_INVALID);
        }
    }

    /** 页面标识是否已被其它页面资源占用 */
    public boolean pageKeyTaken(PageKeyCommand command) {
        return permissionRepository.pageKeyTaken(
                new PageKeyCriteria(command.getPageKey(), command.getExcludeCode()));
    }

    public AuthPermission create(AuthPermission permission) {
        return repoAssembler.toModel(
                permissionRepository.create(repoAssembler.toRecord(permission)));
    }

    public void update(AuthPermission permission) {
        permissionRepository.update(repoAssembler.toRecord(permission));
    }

    public void delete(Long id) {
        permissionRepository.delete(id);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageKeyCommand {

        private String pageKey;
        private String excludeCode;
    }
}
