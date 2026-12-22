package com.lods.authentication.application.port;

import com.lods.authentication.application.model.auth.AuthPolicy;

/**
 * 认证基础设施能力端口：安全随机令牌、摘要与运行配置。
 * 核心跳转：Auth/Session ApplicationService -> {@link AuthenticationPort} -> infrastructure adapter。
 */
public interface AuthenticationPort {

    AuthPolicy policy();

    String issueOpaqueToken();

    String hashToken(String token);
}
