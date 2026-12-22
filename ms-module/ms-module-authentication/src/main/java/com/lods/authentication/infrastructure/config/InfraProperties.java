package com.lods.authentication.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Infrastructure values already supplied by the shared Nacos configuration.
 * Kafka exposes its bootstrap list directly under {@code spring.kafka.*}.
 */
@ConfigurationProperties(prefix = "spring.kafka")
public record InfraProperties(String bootstrapServers) {

    public InfraProperties {
        bootstrapServers = StringUtils.hasText(bootstrapServers)
                ? bootstrapServers
                : "127.0.0.1:29092";
    }
}
