package com.lods.types.error;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ProjectExceptionTest {

    @Test
    void createsExceptionFromFactory() {
        ProjectException exception = ProjectException.of(TestErrorCode.NOT_FOUND);

        assertAll(
                () -> assertSame(TestErrorCode.NOT_FOUND, exception.getErrorCode()),
                () -> assertEquals("TEST_NOT_FOUND", exception.getCode()),
                () -> assertEquals(404, exception.getHttpStatus()),
                () -> assertEquals("资源不存在", exception.getMessage()),
                () -> assertNull(exception.getCause()));
    }

    @Test
    void formatsFactoryArguments() {
        ProjectException exception =
                ProjectException.of(TestErrorCode.FORMATTED, "同步", 3);

        assertAll(
                () -> assertSame(TestErrorCode.FORMATTED, exception.getErrorCode()),
                () -> assertEquals("TEST_FORMATTED", exception.getCode()),
                () -> assertEquals(409, exception.getHttpStatus()),
                () -> assertEquals("任务 同步 第 3 次失败", exception.getMessage()),
                () -> assertNull(exception.getCause()));
    }

    @Test
    void formatsFactoryArgumentsAndPreservesCause() {
        IllegalStateException cause = new IllegalStateException("上游失败");

        ProjectException exception =
                ProjectException.of(TestErrorCode.FORMATTED, cause, "导出", 2);

        assertAll(
                () -> assertSame(TestErrorCode.FORMATTED, exception.getErrorCode()),
                () -> assertEquals("任务 导出 第 2 次失败", exception.getMessage()),
                () -> assertSame(cause, exception.getCause()));
    }

    private enum TestErrorCode implements ProjectErrorCode {
        NOT_FOUND("TEST_NOT_FOUND", "资源不存在", 404),
        FORMATTED("TEST_FORMATTED", "任务 %s 第 %d 次失败", 409);

        private final String code;
        private final String message;
        private final int httpStatus;

        TestErrorCode(String code, String message, int httpStatus) {
            this.code = code;
            this.message = message;
            this.httpStatus = httpStatus;
        }

        @Override
        public String code() {
            return code;
        }

        @Override
        public String message() {
            return message;
        }

        @Override
        public int httpStatus() {
            return httpStatus;
        }
    }
}
