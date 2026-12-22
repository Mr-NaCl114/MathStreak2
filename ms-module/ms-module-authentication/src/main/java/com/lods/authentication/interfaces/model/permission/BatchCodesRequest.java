package com.lods.authentication.interfaces.model.permission;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量操作的目标编码集合。整批校验：任一项不满足条件则整批拒绝。
 */
@Data
public class BatchCodesRequest {

    @NotEmpty(message = "编码列表不能为空")
    private List<String> codes;
}
