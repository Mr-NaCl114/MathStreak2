package com.lods.util;

import com.lods.types.error.ProjectException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowflakeIdGeneratorTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\\d{18}");

    @Test
    void generatesFixed18DigitIds() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(42L);

        for (int index = 0; index < 1_024; index++) {
            String id = generator.nextId();
            assertTrue(ID_PATTERN.matcher(id).matches(), () -> "非 18 位数字 ID: " + id);
        }
    }

    @Test
    void generatesUniqueIdsConcurrently() throws Exception {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(7L);
        int threadCount = 8;
        int idsPerThread = 1_000;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<List<String>>> futures = new ArrayList<>(threadCount);
            for (int threadIndex = 0; threadIndex < threadCount; threadIndex++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("等待并发生成信号超时");
                    }
                    List<String> ids = new ArrayList<>(idsPerThread);
                    for (int idIndex = 0; idIndex < idsPerThread; idIndex++) {
                        ids.add(generator.nextId());
                    }
                    return ids;
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发线程未就绪");
            start.countDown();

            Set<String> uniqueIds = new HashSet<>(threadCount * idsPerThread);
            for (Future<List<String>> future : futures) {
                for (String id : future.get(30, TimeUnit.SECONDS)) {
                    assertTrue(ID_PATTERN.matcher(id).matches(), () -> "非 18 位数字 ID: " + id);
                    assertTrue(uniqueIds.add(id), () -> "并发生成了重复 ID: " + id);
                }
            }
            assertEquals(threadCount * idsPerThread, uniqueIds.size());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void validatesWorkerIdRange() {
        assertAll(
                () -> assertDoesNotThrow(() -> new SnowflakeIdGenerator(0L).nextId()),
                () -> assertDoesNotThrow(() -> new SnowflakeIdGenerator(1_023L).nextId()),
                () -> assertInvalidWorkerId(-1L),
                () -> assertInvalidWorkerId(1_024L),
                () -> assertInvalidWorkerId(Long.MIN_VALUE),
                () -> assertInvalidWorkerId(Long.MAX_VALUE));
    }

    private void assertInvalidWorkerId(long workerId) {
        ProjectException exception = assertThrows(
                ProjectException.class,
                () -> new SnowflakeIdGenerator(workerId));

        assertAll(
                () -> assertEquals(
                        CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID,
                        exception.getErrorCode()),
                () -> assertEquals(
                        "COMMON_SNOWFLAKE_WORKER_INVALID",
                        exception.getCode()),
                () -> assertEquals(500, exception.getHttpStatus()));
    }
}
