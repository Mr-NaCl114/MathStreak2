package com.lods.authentication.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UserPageResponse {

    private List<UserSummaryResponse> items;
    private long total;
}
