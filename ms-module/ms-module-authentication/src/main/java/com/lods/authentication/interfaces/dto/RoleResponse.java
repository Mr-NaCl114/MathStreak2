package com.lods.authentication.interfaces.dto;

import lombok.Data;

@Data
public class RoleResponse {

    private Long id;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private String description;
}
