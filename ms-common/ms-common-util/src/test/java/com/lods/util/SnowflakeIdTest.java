package com.lods.util;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowflakeIdTest {

    private static final String WORKER_PROPERTY = "ms.snowflake.worker-id";
    private static final Pattern ID_PATTERN = Pattern.compile("\\d{18}");

    private static String previousWorkerProperty;

    @BeforeAll
    static void configureWorkerId() {
        previousWorkerProperty = System.getProperty(WORKER_PROPERTY);
        System.setProperty(WORKER_PROPERTY, "42");
    }

    @AfterAll
    static void restoreWorkerId() {
        if (previousWorkerProperty == null) {
            System.clearProperty(WORKER_PROPERTY);
        } else {
            System.setProperty(WORKER_PROPERTY, previousWorkerProperty);
        }
    }

    @Test
    void nextIdReturnsDistinctFixed18DigitIds() {
        Set<String> ids = new HashSet<>();

        for (int index = 0; index < 1_024; index++) {
            String id = SnowflakeId.nextId();
            assertTrue(ID_PATTERN.matcher(id).matches(), () -> "非 18 位数字 ID: " + id);
            assertTrue(ids.add(id), () -> "生成了重复 ID: " + id);
        }
        assertEquals(1_024, ids.size());
    }
}
