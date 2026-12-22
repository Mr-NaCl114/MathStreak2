package com.lods.gateway.infrastructure.config;

import com.lods.gateway.application.port.AuthenticationIntrospector;
import com.lods.gateway.infrastructure.assembler.AuthenticationIntrospectionAssembler;
import com.lods.gateway.infrastructure.client.AuthIntrospectionClient;
import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/**
 * 配置 Authentication 内部调用客户端。
 * 核心跳转：{@link GatewayAuthProperties} -> {@link AuthIntrospectionClient}。
 */
@Configuration(proxyBeanMethods = false)
public class AuthIntrospectionConfiguration {

    @Bean
    @LoadBalanced
    WebClient.Builder authWebClientBuilder(GatewayAuthProperties properties) {
        long timeoutMillis = Math.max(1, properties.introspectTimeout().toMillis());
        int connectTimeoutMillis = (int) Math.min(Integer.MAX_VALUE, timeoutMillis);
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMillis)
                .responseTimeout(properties.introspectTimeout());
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient));
    }

    @Bean
    AuthenticationIntrospector authenticationIntrospector(
            @Qualifier("authWebClientBuilder") WebClient.Builder builder,
            GatewayAuthProperties properties,
            AuthenticationIntrospectionAssembler assembler) {
        return new AuthIntrospectionClient(builder.build(), properties, assembler);
    }
}
