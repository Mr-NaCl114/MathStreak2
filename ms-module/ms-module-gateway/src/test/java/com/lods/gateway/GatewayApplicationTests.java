package com.lods.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false"
})
class GatewayApplicationTests {

    @Autowired
    private RouteDefinitionLocator routeDefinitionLocator;

    @Test
    void contextLoads() {
        assertThat(routeDefinitionLocator).isNotNull();
    }

    @Test
    void sseRouteDisablesResponseTimeoutWithoutAffectingOtherRoutes() {
        List<RouteDefinition> routes = routeDefinitionLocator.getRouteDefinitions()
                .collectList()
                .block();

        RouteDefinition sseRoute = routes.stream()
                .filter(route -> "ms-agent-sse".equals(route.getId()))
                .findFirst()
                .orElseThrow();
        RouteDefinition httpRoute = routes.stream()
                .filter(route -> "ms-agent".equals(route.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(sseRoute.getMetadata()).containsEntry("response-timeout", -1);
        assertThat(httpRoute.getMetadata()).doesNotContainKey("response-timeout");
    }
}
