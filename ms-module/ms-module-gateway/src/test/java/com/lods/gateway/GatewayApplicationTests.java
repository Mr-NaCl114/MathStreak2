package com.lods.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.cloud.gateway.support.RouteMetadataUtils;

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
    void exposesAllModuleRoutesIncludingAgent() {
        List<RouteDefinition> routes = routeDefinitionLocator.getRouteDefinitions()
                .collectList()
                .block();

        assertThat(routes)
                .extracting(RouteDefinition::getId)
                .containsExactlyInAnyOrder(
                        "ms-auth",
                        "ms-gaming",
                        "ms-gaming-ws",
                        "ms-base",
                        "ms-agent-sse",
                        "ms-agent",
                        "ms-draw");
    }

    @Test
    void sseRouteDisablesResponseTimeoutWithoutAffectingAgentHttpRoute() {
        List<RouteDefinition> routes = routeDefinitionLocator.getRouteDefinitions()
                .collectList()
                .block();

        RouteDefinition sseRoute = routes.stream()
                .filter(route -> "ms-agent-sse".equals(route.getId()))
                .findFirst()
                .orElseThrow();
        RouteDefinition agentRoute = routes.stream()
                .filter(route -> "ms-agent".equals(route.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(sseRoute.getMetadata())
                .containsEntry(RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR, -1);
        assertThat(agentRoute.getMetadata())
                .doesNotContainKey(RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR);
    }
}
