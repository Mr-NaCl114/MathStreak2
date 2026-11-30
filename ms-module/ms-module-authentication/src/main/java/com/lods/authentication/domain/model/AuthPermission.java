package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ms_auth_permission")
public class AuthPermission {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String permissionCode;
    private String permissionName;
    private String moduleCode;
    private String actionCode;
    private String riskLevel;
    private Integer requiresApproval;
    private String description;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;

    @TableLogic
    private Integer deleted;
}
