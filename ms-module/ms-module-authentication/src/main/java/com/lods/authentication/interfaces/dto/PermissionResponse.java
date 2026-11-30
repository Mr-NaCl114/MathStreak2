package com.lods.authentication.interfaces.dto;

import lombok.Data;

@Data
public class PermissionResponse {

    private String code;
    private String name;
    private String module;
    private String riskLevel;
    private boolean requiresApproval;
}
