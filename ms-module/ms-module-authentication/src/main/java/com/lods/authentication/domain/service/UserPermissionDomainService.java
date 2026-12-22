package com.lods.authentication.domain.service;

import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.user.UserPermission;
import com.lods.authentication.infrastructure.model.user.UserPermissionLookupCriteria;
import com.lods.authentication.infrastructure.model.user.UserPermissionReplaceCriteria;
import com.lods.authentication.infrastructure.repo.UserPermissionRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户级附加授权（GRANT / DENY）：本模块业务与用户权限表操作。
 * 核心跳转：PermissionGrantDomainService/PermissionAdminService -> {@link UserPermissionDomainService} -> {@link UserPermissionRepository}。
 */
@Service
@RequiredArgsConstructor
public class UserPermissionDomainService {

    private final UserPermissionRepository userPermissionRepository;
    private final RepoAssembler repoAssembler;

    public List<UserPermission> listByUser(Long userId) {
        return repoAssembler.toUserPermissions(userPermissionRepository.listByUser(userId));
    }

    /** 未过期的用户级授权 */
    public List<UserPermission> listEffectiveByUser(EffectiveQuery query) {
        return repoAssembler.toUserPermissions(userPermissionRepository.listEffectiveByUser(
                new UserPermissionLookupCriteria(query.getUserId(), query.getNow())));
    }

    /** 覆盖式替换用户级授权 */
    public void replaceAll(ReplaceCommand command) {
        userPermissionRepository.replaceAll(new UserPermissionReplaceCriteria(
                command.getUserId(), repoAssembler.toPermissionRecords(command.getItems())));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EffectiveQuery {

        private Long userId;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReplaceCommand {

        private Long userId;
        private List<UserPermission> items;
    }
}
