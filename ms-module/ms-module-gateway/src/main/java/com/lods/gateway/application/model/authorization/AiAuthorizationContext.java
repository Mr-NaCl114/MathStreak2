package com.lods.gateway.application.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用层鉴权上下文，组合路由与认证快照供领域判断。
 * 核心跳转：{@link AiAuthorizationApplicationService} -> 领域权限策略。
 */
@Getter
@AllArgsConstructor
public class AiAuthorizationContext {

    private final String path;
    private final AuthenticationSnapshot authentication;
}
