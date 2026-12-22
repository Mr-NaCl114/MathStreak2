package com.lods.authentication.application.model.system;

import lombok.Data;

/** Authentication 基础设施探针汇总。 */
@Data
public class AuthProbeResult {

    private ProbeDetail mysql;
    private ProbeDetail redis;
    private ProbeDetail kafka;
    private ProbeDetail config;
}
