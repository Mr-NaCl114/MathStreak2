package com.lods.authentication.domain.service;

import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.exception.BizException;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.user.AuthUser;
import com.lods.authentication.domain.model.user.UserSummary;
import com.lods.authentication.infrastructure.model.user.UserPageCriteria;
import com.lods.authentication.infrastructure.model.user.UserRoleCountCriteria;
import com.lods.authentication.infrastructure.repo.UserRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户主体：本模块业务与用户表操作。
 * 核心跳转：AuthApplicationService/SessionApplicationService -> {@link UserDomainService} -> {@link UserRepository}。
 */
@Service
@RequiredArgsConstructor
public class UserDomainService {

    private final UserRepository userRepository;
    private final RepoAssembler repoAssembler;

    public AuthUser findById(Long id) {
        return repoAssembler.toModel(userRepository.findById(id));
    }

    public AuthUser requireById(Long id) {
        AuthUser user = findById(id);
        if (user == null) {
            throw new BizException(AuthErrorCode.AUTH_USER_NOT_FOUND);
        }
        return user;
    }

    public AuthUser findByUsername(String username) {
        return repoAssembler.toModel(userRepository.findByUsername(username));
    }

    /** 指定角色下的用户数，可排除某个用户 */
    public long countByRole(CountByRoleCommand command) {
        return userRepository.countByRole(new UserRoleCountCriteria(
                command.getRoleCode(), command.getExcludeUserId()));
    }

    /** 指定角色中仍有用户的角色编码 */
    public List<String> roleCodesInUse(List<String> roleCodes) {
        if (roleCodes.isEmpty()) {
            return List.of();
        }
        return userRepository.roleCodesInUse(roleCodes);
    }

    public long countUsers(String keyword) {
        return userRepository.countUsers(keyword);
    }

    public List<UserSummary> pageUsers(PageUsersCommand command) {
        return repoAssembler.toSummaries(userRepository.pageUsers(
                new UserPageCriteria(command.getKeyword(), command.getOffset(), command.getLimit())));
    }

    public void update(AuthUser user) {
        userRepository.update(repoAssembler.toRecord(user));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CountByRoleCommand {

        private String roleCode;
        private Long excludeUserId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageUsersCommand {

        private String keyword;
        private int offset;
        private int limit;
    }
}
