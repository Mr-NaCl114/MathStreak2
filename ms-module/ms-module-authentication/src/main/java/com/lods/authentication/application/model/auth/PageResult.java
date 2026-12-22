package com.lods.authentication.application.model.auth;

import lombok.Data;

/** 当前身份可见页面项。 */
@Data
public class PageResult {

    private String code;
    private String pageKey;
    private String name;
    private Integer sortOrder;
}
