package com.lods.util;

import com.lods.types.error.ProjectException;
import org.apache.commons.lang3.StringUtils;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Enumeration;

/**
 * 雪花 ID 的公开静态入口。
 * 核心跳转：调用方 -> SnowflakeId -> SnowflakeIdGenerator。
 */
public final class SnowflakeId {

    private static final String WORKER_PROPERTY = "ms.snowflake.worker-id";
    private static final String WORKER_ENV = "MS_SNOWFLAKE_WORKER_ID";
    private static final int MAX_WORKER_ID = 1023;
    private static final SnowflakeIdGenerator GENERATOR =
            new SnowflakeIdGenerator(resolveWorkerId());

    private SnowflakeId() {
    }

    public static String nextId() {
        return GENERATOR.nextId();
    }

    private static long resolveWorkerId() {
        String configured = StringUtils.firstNonBlank(
                System.getProperty(WORKER_PROPERTY),
                System.getenv(WORKER_ENV));
        if (StringUtils.isNotBlank(configured)) {
            try {
                long workerId = Long.parseLong(configured);
                if (workerId < 0L || workerId > MAX_WORKER_ID) {
                    throw ProjectException.of(CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID);
                }
                return workerId;
            } catch (NumberFormatException exception) {
                throw ProjectException.of(
                        CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID,
                        exception);
            }
        }
        return derivedWorkerId();
    }

    private static long derivedWorkerId() {
        try {
            StringBuilder identity = new StringBuilder(
                    InetAddress.getLocalHost().getHostName())
                    .append('|')
                    .append(System.getProperty("java.version"))
                    .append('|')
                    .append(ProcessHandle.current().pid());
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface networkInterface :
                    Collections.list(interfaces == null
                            ? Collections.emptyEnumeration()
                            : interfaces)) {
                byte[] hardwareAddress = networkInterface.getHardwareAddress();
                if (hardwareAddress != null) {
                    identity.append('|');
                    for (byte value : hardwareAddress) {
                        identity.append(String.format("%02x", value));
                    }
                }
            }
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(identity.toString().getBytes(StandardCharsets.UTF_8));
            return ((digest[0] & 0xFFL) << 2 | (digest[1] & 0x03L)) & MAX_WORKER_ID;
        } catch (SocketException | NoSuchAlgorithmException exception) {
            throw ProjectException.of(
                    CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID,
                    exception);
        } catch (Exception exception) {
            throw ProjectException.of(
                    CommonErrorCode.COMMON_SNOWFLAKE_WORKER_INVALID,
                    exception);
        }
    }
}
