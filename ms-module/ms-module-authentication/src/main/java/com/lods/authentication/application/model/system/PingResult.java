package com.lods.authentication.application.model.system;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 服务存活响应。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PingResult {

    private String service;
    private String time;
}
