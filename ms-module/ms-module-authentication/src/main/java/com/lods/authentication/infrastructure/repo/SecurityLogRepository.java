package com.lods.authentication.infrastructure.repo;

import com.lods.authentication.infrastructure.assembler.RepoModelAssembler;
import com.lods.authentication.infrastructure.repo.mapper.SecurityLogMapper;
import com.lods.authentication.infrastructure.model.audit.SecurityLogRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 安全事件日志仓储适配器。
 * 核心跳转：SecurityLogDomainService -> {@link SecurityLogRepository} -> SecurityLogMapper。
 */
@Repository
@RequiredArgsConstructor
public class SecurityLogRepository {

    private final SecurityLogMapper mapper;
    private final RepoModelAssembler assembler;

    public void append(SecurityLogRecord log) {
        mapper.insert(assembler.toRow(log));
    }
}
