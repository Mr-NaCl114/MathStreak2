package com.lods.authentication.domain.port;

import java.time.Duration;

/**
 * 登录失败计数端口：锁定策略属于本模块业务，计数存储由 infrastructure 实现。
 */
public interface LoginAttemptCounter {

    /** 当前失败次数，无记录返回 0 */
    int current(String username);

    /** 失败次数 +1；首次写入时设置锁定时长 */
    void increase(String username, Duration lockDuration);

    void reset(String username);
}
