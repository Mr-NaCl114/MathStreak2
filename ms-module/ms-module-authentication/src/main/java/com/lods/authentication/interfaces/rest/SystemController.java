package com.lods.authentication.interfaces.rest;

import com.lods.authentication.application.service.system.SystemApplicationService;
import com.lods.authentication.interfaces.assembler.InterfaceAssembler;
import com.lods.types.response.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 开发期系统探针 HTTP 适配器，只调用 application 并转换响应。
 * 核心跳转：HTTP -> {@link SystemController} -> SystemApplicationService。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class SystemController {

    private final SystemApplicationService systemService;
    private final InterfaceAssembler assembler;

    @GetMapping("/ping")
    public DataResponse<Map<String, Object>> ping() {
        return DataResponse.success(assembler.toPingResponse(systemService.ping()));
    }

    @GetMapping("/infra")
    public DataResponse<Map<String, Object>> infra() {
        return DataResponse.success(assembler.toProbeResponse(systemService.infra()));
    }
}
