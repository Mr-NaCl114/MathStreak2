package com.lods.authentication.domain.service;

import com.lods.authentication.domain.model.SecurityLog;
import com.lods.authentication.infrastructure.repo.SecurityLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 安全事件日志：只追加。
 */
@Service
@RequiredArgsConstructor
public class SecurityLogDomainService {

    private final SecurityLogMapper securityLogMapper;

    public void append(SecurityLog log) {
        securityLogMapper.insert(log);
    }
}
