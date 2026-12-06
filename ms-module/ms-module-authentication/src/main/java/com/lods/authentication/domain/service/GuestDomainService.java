package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.GuestIdentity;
import com.lods.authentication.infrastructure.repo.GuestIdentityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 游客身份：本模块业务与游客表操作。
 */
@Service
@RequiredArgsConstructor
public class GuestDomainService {

    private static final String ACTIVE = "ACTIVE";

    private final GuestIdentityMapper guestMapper;

    public GuestIdentity create(GuestIdentity guest) {
        guestMapper.insert(guest);
        return guest;
    }

    public GuestIdentity findById(Long id) {
        return guestMapper.selectById(id);
    }

    /** 游客身份是否仍可用 */
    public boolean isUsable(GuestIdentity guest, LocalDateTime now) {
        return guest != null
                && ACTIVE.equals(guest.getStatus())
                && !guest.getExpiresAt().isBefore(now);
    }
}
