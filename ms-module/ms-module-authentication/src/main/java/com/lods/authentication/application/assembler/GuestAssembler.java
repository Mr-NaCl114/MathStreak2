package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.GuestIdentity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;

/**
 * 游客身份的组装。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface GuestAssembler {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "firstSeenAt", source = "now")
    @Mapping(target = "lastSeenAt", source = "now")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    @Mapping(target = "version", constant = "0")
    GuestIdentity toGuest(String guestId, LocalDateTime now, LocalDateTime expiresAt);
}
