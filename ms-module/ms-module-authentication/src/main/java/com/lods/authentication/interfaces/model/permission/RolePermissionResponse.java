package com.lods.authentication.interfaces.model.permission;

import lombok.Data;

import java.util.List;

@Data
public class RolePermissionResponse {

    private String roleCode;
    private List<String> own;
    private List<String> effective;
}
