package com.lods.authentication.domain.service;

import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.exception.AuthErrorCode;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.port.BearerSessionCache;
import com.lods.authentication.infrastructure.model.token.*;
import com.lods.authentication.infrastructure.repo.TokenRepository;
import com.lods.types.error.ProjectException;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 令牌（ACCESS / REFRESH / WS_TICKET）：本模块业务与令牌表操作。
 * 核心跳转：AuthApplicationService/SessionApplicationService -> {@link TokenDomainService} -> {@link TokenRepository}。
 */
@Service
@RequiredArgsConstructor
public class TokenDomainService {

    private final TokenRepository tokenRepository;
    private final RepoAssembler repoAssembler;
    private final BearerSessionCache bearerSessionCache;

    public AuthToken create(AuthToken token) {
        return repoAssembler.toModel(
                tokenRepository.create(repoAssembler.toRecord(token)));
    }

    public AuthToken findByHashAndType(FindTokenCommand command) {
        return repoAssembler.toModel(tokenRepository.findByHashAndType(
                new TokenLookupCriteria(command.getTokenHash(), command.getTokenType())));
    }

    public void update(AuthToken token) {
        tokenRepository.update(repoAssembler.toRecord(token));
    }

    public boolean markUsedIfActive(MarkUsedCommand command) {
        return tokenRepository.markUsedIfActive(
                new TokenMarkUsedCriteria(command.getId(), command.getNow()));
    }

    public void markReplaced(MarkReplacedCommand command) {
        tokenRepository.markReplaced(
                new TokenReplaceCriteria(command.getId(), command.getReplacedById()));
    }

    /** 撤销指定访问令牌 */
    public void revokeAccess(RevokeAccessCommand command) {
        List<String> tokenHashes = tokenRepository.findActiveAccessTokenHashesByJti(
                command.getJti());
        tokenRepository.revokeAccess(new TokenRevokeAccessCriteria(
                command.getJti(), command.getReason(), command.getNow()));
        deleteBearerSessions(tokenHashes);
    }

    /** 撤销主体名下全部有效刷新令牌 */
    public void revokeRefreshBySubject(RevokeSubjectCommand command) {
        tokenRepository.revokeRefreshBySubject(new TokenRevokeSubjectCriteria(
                command.getSubjectType(), command.getSubjectId(),
                command.getReason(), command.getNow()));
    }

    /** 刷新轮换时撤销该家族先前签发的访问令牌 */
    public void revokeAccessByFamily(RevokeAccessFamilyCommand command) {
        if (StringUtils.isBlank(command.getFamilyId())) {
            return;
        }
        List<String> tokenHashes = tokenRepository.findActiveAccessTokenHashesByFamily(
                command.getFamilyId());
        tokenRepository.revokeAccessByFamily(new TokenRevokeAccessFamilyCriteria(
                command.getFamilyId(), command.getReason(), command.getNow()));
        deleteBearerSessions(tokenHashes);
    }

    /** 权限或账号状态变化时撤销主体名下全部有效访问令牌 */
    public void revokeAccessBySubject(RevokeSubjectCommand command) {
        List<String> tokenHashes = tokenRepository.findActiveAccessTokenHashesBySubject(
                command.getSubjectType(), command.getSubjectId());
        tokenRepository.revokeAccessBySubject(new TokenRevokeSubjectCriteria(
                command.getSubjectType(), command.getSubjectId(),
                command.getReason(), command.getNow()));
        deleteBearerSessions(tokenHashes);
    }

    /** 角色权限变化时撤销该角色全部有效访问令牌 */
    public void revokeAccessByRole(RevokeAccessRoleCommand command) {
        List<String> tokenHashes = tokenRepository.findActiveAccessTokenHashesByRole(
                command.getRoleCode());
        tokenRepository.revokeAccessByRole(new TokenRevokeAccessRoleCriteria(
                command.getRoleCode(), command.getReason(), command.getNow()));
        deleteBearerSessions(tokenHashes);
    }

    /** 撤销整个令牌家族（检测到重放时使用） */
    public void revokeFamily(RevokeFamilyCommand command) {
        if (StringUtils.isBlank(command.getFamilyId())) {
            return;
        }
        List<String> tokenHashes = tokenRepository.findActiveAccessTokenHashesByFamily(
                command.getFamilyId());
        tokenRepository.revokeFamily(new TokenRevokeFamilyCriteria(
                command.getFamilyId(), command.getReason(), command.getNow()));
        deleteBearerSessions(tokenHashes);
    }

    private void deleteBearerSessions(List<String> tokenHashes) {
        if (tokenHashes.isEmpty()) {
            return;
        }
        try {
            bearerSessionCache.deleteAll(tokenHashes);
        } catch (ProjectException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw ProjectException.of(AuthErrorCode.AUTH_SESSION_CACHE_UNAVAILABLE, exception);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FindTokenCommand {

        private String tokenHash;
        private TokenType tokenType;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MarkUsedCommand {

        private Long id;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MarkReplacedCommand {

        private Long id;
        private Long replacedById;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeAccessCommand {

        private String jti;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeSubjectCommand {

        private SubjectType subjectType;
        private Long subjectId;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeAccessFamilyCommand {

        private String familyId;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeAccessRoleCommand {

        private String roleCode;
        private RevokeReason reason;
        private LocalDateTime now;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevokeFamilyCommand {

        private String familyId;
        private RevokeReason reason;
        private LocalDateTime now;
    }
}
