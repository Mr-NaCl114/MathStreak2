package com.lods.authentication.application.service.system;

import com.lods.authentication.application.model.system.AuthProbeResult;
import com.lods.authentication.application.model.system.PingResult;
import com.lods.authentication.application.port.SystemProbePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 开发期系统探针用例：只收集应用结果，外部连接由 infrastructure adapter 完成。
 * 核心跳转：SystemController -> {@link SystemApplicationService} -> SystemProbePort。
 */
@Service
@RequiredArgsConstructor
public class SystemApplicationService {

    private final SystemProbePort systemProbePort;

    public PingResult ping() {
        return new PingResult("ms-module-authentication",
                OffsetDateTime.now(ZoneOffset.UTC).toString());
    }

    public AuthProbeResult infra() {
        return systemProbePort.probe();
    }
}
