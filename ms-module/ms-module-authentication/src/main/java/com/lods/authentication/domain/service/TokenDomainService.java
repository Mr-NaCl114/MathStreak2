package com.lods.authentication.domain.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lods.authentication.domain.model.AuthToken;
import com.lods.authentication.infrastructure.repo.AuthTokenMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 令牌（ACCESS / REFRESH / WS_TICKET）：本模块业务与令牌表操作。
 */
@Service
@RequiredArgsConstructor
public class TokenDomainService {

    private static final String ACCESS = "ACCESS";
    private static final String REFRESH = "REFRESH";
    private static final String ACTIVE = "ACTIVE";
    private static final String REVOKED = "REVOKED";

    private final AuthTokenMapper tokenMapper;

    public AuthToken create(AuthToken token) {
        tokenMapper.insert(token);
        return token;
    }

    public AuthToken findById(Long id) {
        return tokenMapper.selectById(id);
    }

    public AuthToken findByHashAndType(String tokenHash, String tokenType) {
        return tokenMapper.selectOne(new LambdaQueryWrapper<AuthToken>()
                .eq(AuthToken::getTokenHash, tokenHash)
                .eq(AuthToken::getTokenType, tokenType));
    }

    public AuthToken findByJtiAndType(String jti, String tokenType) {
        return tokenMapper.selectOne(new LambdaQueryWrapper<AuthToken>()
                .eq(AuthToken::getJti, jti)
                .eq(AuthToken::getTokenType, tokenType));
    }

    public void update(AuthToken token) {
        tokenMapper.updateById(token);
    }

    /** 撤销指定访问令牌 */
    public void revokeAccess(String jti, String reason, LocalDateTime now) {
        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getJti, jti)
                .eq(AuthToken::getTokenType, ACCESS)
                .set(AuthToken::getStatus, REVOKED)
                .set(AuthToken::getRevokedAt, now)
                .set(AuthToken::getRevokeReason, reason));
    }

    /** 撤销主体名下全部有效刷新令牌 */
    public void revokeRefreshBySubject(String subjectType, Long subjectId, String reason, LocalDateTime now) {
        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getSubjectType, subjectType)
                .eq(AuthToken::getSubjectId, subjectId)
                .eq(AuthToken::getTokenType, REFRESH)
                .eq(AuthToken::getStatus, ACTIVE)
                .set(AuthToken::getStatus, REVOKED)
                .set(AuthToken::getRevokedAt, now)
                .set(AuthToken::getRevokeReason, reason));
    }

    /** 撤销整个刷新令牌家族（检测到重放时使用） */
    public void revokeFamily(String familyId, String reason, LocalDateTime now) {
        tokenMapper.update(null, new LambdaUpdateWrapper<AuthToken>()
                .eq(AuthToken::getFamilyId, familyId)
                .eq(AuthToken::getStatus, ACTIVE)
                .set(AuthToken::getStatus, REVOKED)
                .set(AuthToken::getRevokedAt, now)
                .set(AuthToken::getRevokeReason, reason));
    }

    /** 令牌状态是否仍可用于访问 */
    public boolean isUsableAccess(AuthToken token, LocalDateTime now) {
        return token != null
                && ACTIVE.equals(token.getStatus())
                && !token.getExpiresAt().isBefore(now);
    }

    public List<AuthToken> listBySubject(String subjectType, Long subjectId) {
        return tokenMapper.selectList(new LambdaQueryWrapper<AuthToken>()
                .eq(AuthToken::getSubjectType, subjectType)
                .eq(AuthToken::getSubjectId, subjectId));
    }
}
