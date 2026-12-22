package com.lods.authentication.interfaces.model.auth;

import lombok.Data;

import java.util.List;

@Data
public class MeResponse {

    private Long id;
    private String nickname;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;

    /**
     * 可见页面：所有身份都会下发，前端据此控制菜单与页签。
     */
    private List<PageResponse> pages;

    /**
     * 可执行 API 权限码：仅系统管理员下发，其余角色为空列表。
     * 服务端仍对所有 API 做强校验，这里只是不把能力清单交给下级角色。
     */
    private List<String> permissions;

    private Integer permissionVersion;
    private boolean guest;
}
