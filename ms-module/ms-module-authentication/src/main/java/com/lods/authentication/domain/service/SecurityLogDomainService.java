package com.lods.authentication.domain.service;

import com.lods.authentication.domain.assembler.RepoAssembler;
import com.lods.authentication.domain.model.audit.SecurityLog;
import com.lods.authentication.infrastructure.repo.SecurityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 安全事件日志：只追加。
 * 核心跳转：AuthApplicationService/PermissionAdminService -> {@link SecurityLogDomainService} -> {@link SecurityLogRepository}。
 */
@Service
@RequiredArgsConstructor
public class SecurityLogDomainService {

    private final SecurityLogRepository securityLogRepository;
    private final RepoAssembler repoAssembler;

    public void append(SecurityLog log) {
        securityLogRepository.append(repoAssembler.toRecord(log));
    }
}
