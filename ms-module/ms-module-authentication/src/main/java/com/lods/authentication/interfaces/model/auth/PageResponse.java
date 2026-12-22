package com.lods.authentication.interfaces.model.auth;

import lombok.Data;

/**
 * 页面资源：后端只表达“可见性”，前端据此决定菜单与页签是否出现。
 */
@Data
public class PageResponse {

    private String code;
    private String pageKey;
    private String name;
    private Integer sortOrder;
}
