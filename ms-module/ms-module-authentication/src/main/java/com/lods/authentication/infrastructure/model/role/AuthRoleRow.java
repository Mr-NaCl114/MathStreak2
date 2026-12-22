package com.lods.authentication.infrastructure.model.role;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.role.RoleStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 角色表持久化行；仅用于 MyBatis 读写。 */
@Data
@TableName("ms_auth_role")
public class AuthRoleRow {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String roleCode;
    private String roleName;
    private Integer roleLevel;
    private String parentRoleCode;
    private Integer builtIn;
    private String description;
    private Integer sortOrder;
    private RoleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;

    @TableLogic
    private Integer deleted;
}
