package com.lods.authentication.application.model.system;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 单项基础设施探针结果。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProbeDetail {

    private String status;
    private String detail;
    private long costMs;
}
