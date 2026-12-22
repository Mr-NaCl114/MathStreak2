package com.lods.gateway.infrastructure.assembler;

import com.lods.gateway.application.model.authorization.AuthenticationSnapshot;
import com.lods.gateway.infrastructure.model.authorization.AuthIntrospectionPayload;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * 将认证服务外部响应模型转换为应用层认证快照。
 * 核心跳转：{@link com.lods.gateway.infrastructure.client.AuthIntrospectionClient}
 * -> 应用认证内省端口。
 */
@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuthenticationIntrospectionAssembler {

    AuthenticationSnapshot toSnapshot(AuthIntrospectionPayload payload);
}
