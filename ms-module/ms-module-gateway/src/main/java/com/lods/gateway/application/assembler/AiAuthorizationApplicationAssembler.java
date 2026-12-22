package com.lods.gateway.application.assembler;

import com.lods.gateway.application.model.authorization.AiAuthorizationContext;
import com.lods.gateway.application.model.authorization.AiAuthorizationIdentity;
import com.lods.gateway.domain.model.authorization.AiPermissionCommand;
import com.lods.gateway.domain.model.authorization.AiPermissionDecision;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 转换 AI 鉴权应用层值与领域层值对象。
 * 核心跳转：应用鉴权用例 -> 领域权限策略。
 */
@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AiAuthorizationApplicationAssembler {

    @Mapping(target = "principal", source = "authentication")
    AiPermissionCommand toDomainCommand(AiAuthorizationContext context);

    AiAuthorizationIdentity toIdentity(AiPermissionDecision decision);
}
