package com.lods.authentication.infrastructure.model.permission;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 页面标识占用检查条件。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageKeyCriteria {

    private String pageKey;
    private String excludeCode;
}
