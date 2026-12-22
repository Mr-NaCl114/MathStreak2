package com.lods.gateway.interfaces.assembler;

import com.lods.gateway.application.model.authorization.AiAuthorizationCommand;
import com.lods.gateway.application.model.authorization.AiAuthorizationIdentity;
import com.lods.gateway.application.model.authorization.AiAuthorizationResult;
import com.lods.gateway.interfaces.model.authorization.AiAuthorizationInput;
import com.lods.gateway.interfaces.model.authorization.TrustedIdentity;
import com.lods.gateway.interfaces.model.authorization.TrustedRequestContext;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * 转换接口层鉴权值与应用层鉴权值对象。
 * 核心跳转：AI 鉴权过滤器 -> 应用鉴权用例。
 */
@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AiAuthorizationInterfaceAssembler {

    AiAuthorizationCommand toCommand(AiAuthorizationInput input);

    TrustedIdentity toTrustedIdentity(AiAuthorizationIdentity identity);

    TrustedRequestContext toTrustedContext(AiAuthorizationResult result);
}
