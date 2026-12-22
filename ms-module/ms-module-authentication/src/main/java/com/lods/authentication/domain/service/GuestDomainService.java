package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.guest.GuestStatus;
import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.guest.GuestIdentity;
import com.lods.authentication.infrastructure.repo.GuestRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 游客身份：本模块业务与游客表操作。
 * 核心跳转：AuthApplicationService/SessionApplicationService -> {@link GuestDomainService} -> {@link GuestRepository}。
 */
@Service
@RequiredArgsConstructor
public class GuestDomainService {

    private final GuestRepository guestRepository;
    private final RepoAssembler repoAssembler;

    public GuestIdentity create(GuestIdentity guest) {
        return repoAssembler.toModel(guestRepository.create(repoAssembler.toRecord(guest)));
    }

    public GuestIdentity findById(Long id) {
        return repoAssembler.toModel(guestRepository.findById(id));
    }

    /** 游客身份是否仍可用 */
    public boolean isUsable(UsabilityCommand command) {
        GuestIdentity guest = command.getGuest();
        return guest != null && guest.getStatus() == GuestStatus.ACTIVE
                && !guest.getExpiresAt().isBefore(command.getNow());
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UsabilityCommand {

        private GuestIdentity guest;
        private LocalDateTime now;
    }
}
