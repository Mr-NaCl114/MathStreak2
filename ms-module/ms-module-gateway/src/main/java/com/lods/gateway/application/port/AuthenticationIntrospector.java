package com.lods.gateway.application.port;

import com.lods.gateway.application.model.authorization.AuthenticationSnapshot;
import reactor.core.publisher.Mono;

/**
 * 认证内省端口，由基础设施实现外部认证服务调用。
 * 核心跳转：{@link com.lods.gateway.application.service.authorization.AiAuthorizationApplicationService}
 * -> 基础设施认证内省客户端。
 */
@FunctionalInterface
public interface AuthenticationIntrospector {

    Mono<AuthenticationSnapshot> introspect(String bearerToken);
}
