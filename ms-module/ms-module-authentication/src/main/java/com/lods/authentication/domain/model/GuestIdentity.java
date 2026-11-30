package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ms_auth_guest_identity")
public class GuestIdentity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String guestId;
    private String status;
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
