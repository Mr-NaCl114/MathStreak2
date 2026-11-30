package com.lods.authentication.interfaces.dto;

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
        private String effect;
        private String scopeType;
        private String scopeValue;
    }
}
