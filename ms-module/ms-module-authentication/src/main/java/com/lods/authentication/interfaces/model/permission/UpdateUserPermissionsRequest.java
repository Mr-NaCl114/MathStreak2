package com.lods.authentication.interfaces.model.permission;

import com.lods.authentication.domain.model.permission.GrantEffect;
import com.lods.authentication.domain.model.permission.PermissionScopeType;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UpdateUserPermissionsRequest {

    @Valid
    private List<Item> overrides = new ArrayList<>();

    @Data
    public static class Item {

        private String permissionCode;
        private GrantEffect effect;
        private PermissionScopeType scopeType;
        private String scopeValue;
    }
}
