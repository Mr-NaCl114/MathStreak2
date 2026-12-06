package com.lods.authentication.interfaces.dto;

import lombok.Data;

@Data
public class PermissionResponse {

    private String code;
    private String name;
    /** PAGE 页面可见性 / API 接口能力 */
    private String type;
    private String module;
    /** PAGE 类型对应的前端页面标识 */
    private String pageKey;
    private Integer sortOrder;
    private String riskLevel;
    private boolean requiresApproval;
    private String description;
}
