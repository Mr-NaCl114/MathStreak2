package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lods.authentication.domain.model.token.SubjectType;
import com.lods.authentication.domain.model.token.TokenStatus;
import com.lods.authentication.domain.model.token.TokenType;
import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.model.token.*;
import com.lods.authentication.infrastructure.repo.mapper.AuthTokenMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

/**
 * 统一令牌仓储适配器。
 * 核心跳转：TokenDomainService -> {@link TokenRepository} -> AuthTokenMapper。
 */
@Repository
@RequiredArgsConstructor
public class TokenRepository {

    private final AuthTokenMapper mapper;
    private final RepoModelAssembler assembler;

    public AuthTokenRecord create(AuthTokenRecord token) {
        AuthTokenRow row = assembler.toRow(token);
        mapper.insert(row);
        return assembler.toRecord(row);
    }

    public AuthTokenRecord findByHashAndType(TokenLookupCriteria criteria) {
        return assembler.toRecord(mapper.selectOne(new LambdaQueryWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getTokenHash, criteria.getTokenHash())
                .eq(AuthTokenRow::getTokenType, criteria.getTokenType())));
    }

    public void update(AuthTokenRecord token) {
        mapper.updateById(assembler.toRow(token));
    }

    public boolean markUsedIfActive(TokenMarkUsedCriteria criteria) {
        return mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getId, criteria.getId())
                .eq(AuthTokenRow::getTokenType, TokenType.REFRESH)
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .gt(AuthTokenRow::getExpiresAt, criteria.getUsedAt())
                .set(AuthTokenRow::getStatus, TokenStatus.USED)
                .set(AuthTokenRow::getUsedAt, criteria.getUsedAt())) == 1;
    }

    public List<String> findActiveAccessTokenHashesByJti(String jti) {
        return findActiveAccessTokenHashes(new LambdaQueryWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getJti, jti));
    }

    public List<String> findActiveAccessTokenHashesByFamily(String familyId) {
        return findActiveAccessTokenHashes(new LambdaQueryWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getFamilyId, familyId));
    }

    public List<String> findActiveAccessTokenHashesBySubject(SubjectType subjectType,
                                                              Long subjectId) {
        return findActiveAccessTokenHashes(new LambdaQueryWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getSubjectType, subjectType)
                .eq(AuthTokenRow::getSubjectId, subjectId));
    }

    public List<String> findActiveAccessTokenHashesByRole(String roleCode) {
        return findActiveAccessTokenHashes(new LambdaQueryWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getRoleCode, roleCode));
    }

    public void markReplaced(TokenReplaceCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getId, criteria.getId())
                .set(AuthTokenRow::getReplacedById, criteria.getReplacedById()));
    }

    public void revokeAccess(TokenRevokeAccessCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getJti, criteria.getJti())
                .eq(AuthTokenRow::getTokenType, TokenType.ACCESS)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    public void revokeAccessByFamily(TokenRevokeAccessFamilyCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getFamilyId, criteria.getFamilyId())
                .eq(AuthTokenRow::getTokenType, TokenType.ACCESS)
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    public void revokeAccessBySubject(TokenRevokeSubjectCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getSubjectType, criteria.getSubjectType())
                .eq(AuthTokenRow::getSubjectId, criteria.getSubjectId())
                .eq(AuthTokenRow::getTokenType, TokenType.ACCESS)
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    public void revokeAccessByRole(TokenRevokeAccessRoleCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getRoleCode, criteria.getRoleCode())
                .eq(AuthTokenRow::getTokenType, TokenType.ACCESS)
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    public void revokeRefreshBySubject(TokenRevokeSubjectCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getSubjectType, criteria.getSubjectType())
                .eq(AuthTokenRow::getSubjectId, criteria.getSubjectId())
                .eq(AuthTokenRow::getTokenType, TokenType.REFRESH)
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    public void revokeFamily(TokenRevokeFamilyCriteria criteria) {
        mapper.update(null, new LambdaUpdateWrapper<AuthTokenRow>()
                .eq(AuthTokenRow::getFamilyId, criteria.getFamilyId())
                .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE)
                .set(AuthTokenRow::getStatus, TokenStatus.REVOKED)
                .set(AuthTokenRow::getRevokedAt, criteria.getRevokedAt())
                .set(AuthTokenRow::getRevokeReason, criteria.getReason()));
    }

    private List<String> findActiveAccessTokenHashes(LambdaQueryWrapper<AuthTokenRow> query) {
        return mapper.selectList(query
                        .select(AuthTokenRow::getTokenHash)
                        .eq(AuthTokenRow::getTokenType, TokenType.ACCESS)
                        .eq(AuthTokenRow::getStatus, TokenStatus.ACTIVE))
                .stream()
                .map(AuthTokenRow::getTokenHash)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
