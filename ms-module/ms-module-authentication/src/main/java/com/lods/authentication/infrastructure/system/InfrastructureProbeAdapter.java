package com.lods.authentication.infrastructure.system;

import com.lods.authentication.application.model.system.AuthProbeResult;
import com.lods.authentication.application.model.system.ProbeDetail;
import com.lods.authentication.application.port.SystemProbePort;
import com.lods.authentication.infrastructure.config.InfraProperties;
import com.lods.authentication.infrastructure.repo.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * 开发期基础设施探针适配器，连接细节与异常归类均留在 infrastructure。
 * 核心跳转：SystemApplicationService -> {@link InfrastructureProbeAdapter} -> MySQL/Redis/Kafka。
 */
@Component
@RequiredArgsConstructor
public class InfrastructureProbeAdapter implements SystemProbePort {

    private final RoleRepository roleRepository;
    private final StringRedisTemplate redisTemplate;
    private final InfraProperties infraProperties;

    @Override
    public AuthProbeResult probe() {
        AuthProbeResult result = new AuthProbeResult();
        result.setMysql(probe(this::probeMysql));
        result.setRedis(probe(this::probeRedis));
        result.setKafka(probe(this::probeKafka));
        result.setConfig(probe(this::probeConfig));
        return result;
    }

    private ProbeDetail probe(Probe probe) {
        long start = System.nanoTime();
        try {
            return new ProbeDetail("UP", probe.run(), (System.nanoTime() - start) / 1_000_000);
        } catch (Exception exception) {
            return new ProbeDetail("DOWN",
                    exception.getClass().getSimpleName() + ": " + exception.getMessage(),
                    (System.nanoTime() - start) / 1_000_000);
        }
    }

    private String probeMysql() {
        return "ms_auth_role rows=" + roleRepository.countAll();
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

    private String probeConfig() {
        return "accessToken=opaque, kafka=" + infraProperties.bootstrapServers();
    }

    @FunctionalInterface
    private interface Probe {
        String run() throws Exception;
    }
}
