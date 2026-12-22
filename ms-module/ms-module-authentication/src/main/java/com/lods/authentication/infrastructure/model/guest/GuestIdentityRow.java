package com.lods.authentication.infrastructure.model.guest;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.guest.GuestStatus;
import lombok.Data;

import java.time.LocalDateTime;

/** 游客表持久化行；仅用于 MyBatis 读写。 */
@Data
@TableName("ms_auth_guest_identity")
public class GuestIdentityRow {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String guestId;
    private GuestStatus status;
    private LocalDateTime firstSeenAt;
    private LocalDateTime lastSeenAt;
    private LocalDateTime expiresAt;
    private String ipHash;
    private String userAgentHash;
    private Long convertedUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
}
