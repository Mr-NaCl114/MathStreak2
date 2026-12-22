package com.lods.authentication.infrastructure.assembler;

import com.lods.authentication.application.model.auth.AuthPolicy;
import com.lods.authentication.infrastructure.config.AuthProperties;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * 外部配置到应用策略的隐式转换。
 * 核心跳转：Infrastructure Adapter -> {@link InfrastructureAssembler} -> Application。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface InfrastructureAssembler {

    AuthPolicy toPolicy(AuthProperties properties);
}
