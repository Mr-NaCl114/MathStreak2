package com.lods.authentication.domain.service;

import com.lods.authentication.domain.port.LoginAttemptCounter;
import lombok.RequiredArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 登录失败计数与锁定判断：计数存储由 infrastructure 实现。
 * 核心跳转：AuthApplicationService -> {@link LoginAttemptDomainService} -> LoginAttemptCounter。
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptDomainService {

    private final LoginAttemptCounter counter;

    /** 是否已达锁定阈值 */
    public boolean locked(LockCheck command) {
        return counter.current(command.getUsername()) >= command.getMaxFailures();
    }

    public void recordFailure(RecordFailureCommand command) {
        counter.increase(command.getUsername(), command.getLockDuration());
    }

    public void reset(String username) {
        counter.reset(username);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LockCheck {

        private String username;
        private int maxFailures;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecordFailureCommand {

        private String username;
        private Duration lockDuration;
    }
}
