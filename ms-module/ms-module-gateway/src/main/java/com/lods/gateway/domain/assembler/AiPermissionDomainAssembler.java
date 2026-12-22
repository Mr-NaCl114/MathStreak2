package com.lods.gateway.domain.assembler;

import com.lods.gateway.domain.model.authorization.AiPermissionCommand;
import com.lods.gateway.domain.model.authorization.AiPermissionEvaluation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 将领域权限命令转换为权限策略所需的精简值对象。
 * 核心跳转：领域权限命令 -> {@link com.lods.gateway.domain.service.AiPermissionPolicy}。
 */
@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AiPermissionDomainAssembler {

    @Mapping(target = "permissions", source = "principal.permissions")
    AiPermissionEvaluation toEvaluation(AiPermissionCommand command);
}
