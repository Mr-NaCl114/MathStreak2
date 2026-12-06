package com.lods.authentication.domain.service;

import com.lods.authentication.domain.port.LoginAttemptCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 登录失败计数与锁定判断：计数存储由 infrastructure 实现。
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptDomainService {

    private final LoginAttemptCounter counter;

    /** 是否已达锁定阈值 */
    public boolean locked(String username, int maxFailures) {
        return counter.current(username) >= maxFailures;
    }

    public void recordFailure(String username, Duration lockDuration) {
        counter.increase(username, lockDuration);
    }

    public void reset(String username) {
        counter.reset(username);
    }
}
