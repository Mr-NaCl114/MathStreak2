package com.lods.authentication.interfaces.dto;

import lombok.Data;

import java.util.List;

@Data
public class MeResponse {

    private Long id;
    private String nickname;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private List<String> permissions;
    private Integer permissionVersion;
    private boolean guest;
}
