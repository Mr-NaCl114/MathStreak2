package com.lods.authentication.domain.model.guest;

import com.lods.authentication.domain.model.guest.GuestStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class GuestIdentity {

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
