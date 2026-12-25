package com.lods.util;

import com.lods.types.error.ProjectException;

import java.time.Instant;

/**
 * 生成固定 18 位、线程安全的字符串雪花 ID。
 * 核心跳转：调用方 -> SnowflakeIdGenerator -> 59 位时间/worker/序列载荷。
 */
public final class SnowflakeIdGenerator {

    private static final long EPOCH_MILLIS = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli();
    private static final long ID_BASE = 100_000_000_000_000_000L;
    private static final int WORKER_BITS = 10;
    private static final int SEQUENCE_BITS = 9;
    private static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1;
    private static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1;
    private static final long MAX_TIMESTAMP = (1L << 40) - 1;

    private final long workerId;
    private long lastTimestamp = -1L;
    private long sequence;

    public SnowflakeIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw ProjectException.of(CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID);
        }
        this.workerId = workerId;
    }

    public synchronized String nextId() {
        long timestamp = System.currentTimeMillis();
        if (timestamp < lastTimestamp) {
            throw ProjectException.of(CommonErrorCode.COMMON_SNOWFLAKE_CLOCK_ROLLBACK);
        }
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1L) & MAX_SEQUENCE;
            if (sequence == 0L) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }
        long elapsed = timestamp - EPOCH_MILLIS;
        if (elapsed < 0L) {
            throw ProjectException.of(CommonErrorCode.COMMON_SNOWFLAKE_EPOCH_INVALID);
        }
        if (elapsed > MAX_TIMESTAMP) {
            throw ProjectException.of(CommonErrorCode.COMMON_SNOWFLAKE_TIMESTAMP_EXHAUSTED);
        }
        lastTimestamp = timestamp;
        long payload = (elapsed << (WORKER_BITS + SEQUENCE_BITS))
                | (workerId << SEQUENCE_BITS)
                | sequence;
        return Long.toString(ID_BASE + payload);
    }

    private long waitNextMillis(long previousTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= previousTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
