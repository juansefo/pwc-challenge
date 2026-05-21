package com.pwc.domain.port.in;

import com.pwc.domain.model.Route;
import reactor.core.publisher.Mono;

public interface RoutingUseCase {

    Mono<Route> findRoute(String origin, String destination);
}
