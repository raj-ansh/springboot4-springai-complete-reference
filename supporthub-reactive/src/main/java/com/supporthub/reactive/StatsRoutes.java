package com.supporthub.reactive;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.util.Map;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

/**
 * The functional alternative to annotations: routes are plain Java values, built and
 * tested like any other code, with no reflection or annotation scanning.
 */
@Configuration
public class StatsRoutes {

    @Bean
    RouterFunction<ServerResponse> statsRouter(LiveTicketService service) {
        return route(GET("/api/stats"), request ->
                service.activeCount().flatMap(count ->
                        ServerResponse.ok().bodyValue(Map.of("active", count))));
    }
}
