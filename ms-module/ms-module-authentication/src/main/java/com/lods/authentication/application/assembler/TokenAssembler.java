package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.AuthToken;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;

/**
 * 三类令牌的组装。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TokenAssembler {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tokenType", constant = "ACCESS")
    @Mapping(target = "status", constant = "ACTIVE")
    AuthToken toAccessToken(String jti, String subjectType, Long subjectId, String roleCode,
                            Integer permissionVersion, String clientType, String ip, String userAgent,
                            LocalDateTime issuedAt, LocalDateTime expiresAt);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tokenType", constant = "REFRESH")
    @Mapping(target = "status", constant = "ACTIVE")
    AuthToken toRefreshToken(String jti, String tokenHash, String subjectType, Long subjectId, String roleCode,
                             Integer permissionVersion, String familyId, Long parentId, String clientType,
                             String ip, String userAgent, LocalDateTime issuedAt, LocalDateTime expiresAt);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tokenType", constant = "WS_TICKET")
    @Mapping(target = "channel", constant = "GAME")
    @Mapping(target = "status", constant = "ACTIVE")
    AuthToken toWsTicket(String jti, String tokenHash, String subjectType, Long subjectId, String roleCode,
                         Integer permissionVersion, String clientType, String ip, String userAgent,
                         LocalDateTime issuedAt, LocalDateTime expiresAt);
}
