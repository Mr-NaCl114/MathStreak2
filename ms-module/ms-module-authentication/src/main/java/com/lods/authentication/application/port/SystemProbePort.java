package com.lods.authentication.application.port;

import com.lods.authentication.application.model.system.AuthProbeResult;

/**
 * 基础设施探针端口：应用层只收集结果，Redis/Kafka/MySQL 连接位于 adapter。
 */
public interface SystemProbePort {

    AuthProbeResult probe();
}
