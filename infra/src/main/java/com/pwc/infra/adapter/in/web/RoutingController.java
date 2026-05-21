package com.pwc.infra.adapter.in.web;

import com.pwc.domain.port.in.RoutingUseCase;
import com.pwc.infra.adapter.in.web.dto.RouteResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/routing")
public class RoutingController {

    private final RoutingUseCase routingUseCase;

    public RoutingController(RoutingUseCase routingUseCase) {
        this.routingUseCase = routingUseCase;
    }

    @GetMapping("/{origin}/{destination}")
    public Mono<RouteResponse> findRoute(@PathVariable String origin,
                                         @PathVariable String destination) {
        return routingUseCase.findRoute(origin, destination).map(RouteResponse::from);
    }
}
