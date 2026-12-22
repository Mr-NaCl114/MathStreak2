package com.lods.authentication.domain.service;

import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.token.RevokeReason;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.domain.model.token.AuthToken;
import com.lods.authentication.infrastructure.repo.TokenRepository;
import com.lods.authentication.infrastructure.model.token.TokenLookupCriteria;
import com.lods.authentication.infrastructure.model.token.TokenMarkUsedCriteria;
import com.lods.authentication.infrastructure.model.token.TokenReplaceCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeAccessCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeFamilyCriteria;
import com.lods.authentication.infrastructure.model.token.TokenRevokeSubjectCriteria;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 令牌（ACCESS / REFRESH / WS_TICKET）：本模块业务与令牌表操作。
 * 核心跳转：AuthApplicationService/SessionApplicationService -> {@link TokenDomainService} -> {@link TokenRepository}。
 */
@Service
@RequiredArgsConstructor
public class TokenDomainService {

    private final TokenRepository tokenRepository;
    private final RepoAssembler repoAssembler;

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
        tokenRepository.revokeAccess(new TokenRevokeAccessCriteria(
                command.getJti(), command.getReason(), command.getNow()));
    }

    /** 撤销主体名下全部有效刷新令牌 */
    public void revokeRefreshBySubject(RevokeSubjectCommand command) {
        tokenRepository.revokeRefreshBySubject(new TokenRevokeSubjectCriteria(
                command.getSubjectType(), command.getSubjectId(),
                command.getReason(), command.getNow()));
    }

    /** 撤销整个刷新令牌家族（检测到重放时使用） */
    public void revokeFamily(RevokeFamilyCommand command) {
        tokenRepository.revokeFamily(new TokenRevokeFamilyCriteria(
                command.getFamilyId(), command.getReason(), command.getNow()));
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
    public static class RevokeFamilyCommand {

        private String familyId;
        private RevokeReason reason;
        private LocalDateTime now;
    }
}
