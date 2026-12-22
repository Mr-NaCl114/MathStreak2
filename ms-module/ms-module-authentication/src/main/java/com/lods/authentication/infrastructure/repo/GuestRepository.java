package com.lods.authentication.infrastructure.repo;

import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.repo.mapper.GuestIdentityMapper;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRecord;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 游客身份仓储适配器。
 * 核心跳转：GuestDomainService -> {@link GuestRepository} -> GuestIdentityMapper。
 */
@Repository
@RequiredArgsConstructor
public class GuestRepository {

    private final GuestIdentityMapper mapper;
    private final RepoModelAssembler assembler;

    public GuestIdentityRecord create(GuestIdentityRecord guest) {
        GuestIdentityRow row = assembler.toRow(guest);
        mapper.insert(row);
        return assembler.toRecord(row);
    }

    public GuestIdentityRecord findById(Long id) {
        return assembler.toRecord(mapper.selectById(id));
    }
}
