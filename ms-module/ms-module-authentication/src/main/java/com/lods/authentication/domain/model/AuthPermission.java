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
    /** PAGE 页面可见性 / API 接口能力 */
    private String permType;
    /** PAGE 类型对应的前端页面标识（路由或页签） */
    private String pageKey;
    /** PAGE 类型的展示顺序 */
    private Integer sortOrder;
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
