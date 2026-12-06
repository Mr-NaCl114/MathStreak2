package com.lods.authentication.interfaces.rest;

import com.lods.authentication.domain.service.RoleDomainService;
import com.lods.authentication.infrastructure.config.AuthProperties;
import com.lods.authentication.infrastructure.config.InfraProperties;
import com.lods.types.response.DataResponse;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * 开发期基础设施探针，不属于业务接口。正式部署时应下线或限制为管理员可访问。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class SystemController {

    private final RoleDomainService roleService;
    private final StringRedisTemplate redisTemplate;
    private final InfraProperties infraProperties;
    private final AuthProperties authProperties;

    @GetMapping("/ping")
    public DataResponse<Map<String, Object>> ping() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "ms-module-authentication");
        body.put("time", OffsetDateTime.now(ZoneOffset.UTC).toString());
        return DataResponse.success(body);
    }

    @GetMapping("/infra")
    public DataResponse<Map<String, Object>> infra() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mysql", probe(this::probeMysql));
        result.put("redis", probe(this::probeRedis));
        result.put("kafka", probe(this::probeKafka));
        result.put("config", probe(this::probeConfig));
        return DataResponse.success(result);
    }

    /** 只暴露配置来源，不输出任何密钥内容 */
    private String probeConfig() {
        return "issuer=" + authProperties.issuer()
                + ", jwtSecret=" + (authProperties.usingFallbackSecret() ? "DEV_FALLBACK" : "NACOS")
                + ", kafka=" + infraProperties.bootstrapServers();
    }

    private Map<String, Object> probe(Probe probe) {
        long start = System.nanoTime();
        try {
            String detail = probe.run();
            return Map.of(
                    "status", "UP",
                    "detail", detail,
                    "costMs", (System.nanoTime() - start) / 1_000_000);
        } catch (Exception e) {
            return Map.of(
                    "status", "DOWN",
                    "detail", e.getClass().getSimpleName() + ": " + e.getMessage(),
                    "costMs", (System.nanoTime() - start) / 1_000_000);
        }
    }

    private String probeMysql() {
        Long count = roleService.countAll();
        return "ms_auth_role rows=" + count;
    }

    private String probeRedis() {
        String key = "ms:probe:authentication";
        String value = String.valueOf(System.currentTimeMillis());
        redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(30));
        String read = redisTemplate.opsForValue().get(key);
        redisTemplate.delete(key);
        return value.equals(read) ? "set/get ok" : "set/get mismatch";
    }

    private String probeKafka() throws Exception {
        Properties props = new Properties();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, infraProperties.bootstrapServers());
        props.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000);
        props.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 5000);
        try (AdminClient client = AdminClient.create(props)) {
            var cluster = client.describeCluster();
            int nodes = cluster.nodes().get(5, TimeUnit.SECONDS).size();
            String clusterId = cluster.clusterId().get(5, TimeUnit.SECONDS);
            return "brokers=" + nodes + ", clusterId=" + clusterId;
        }
    }

    @FunctionalInterface
    private interface Probe {
        String run() throws Exception;
    }
}
