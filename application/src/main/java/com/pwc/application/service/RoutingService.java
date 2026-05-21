package com.pwc.application.service;

import com.pwc.domain.model.CountryCode;
import com.pwc.domain.model.Route;
import com.pwc.domain.port.in.RoutingUseCase;
import com.pwc.domain.port.out.CountryGateway;
import reactor.core.publisher.Mono;

public class RoutingService implements RoutingUseCase {

	private final CountryGateway countryGateway;

	public RoutingService(CountryGateway countryGateway) {
		this.countryGateway = countryGateway;
	}

	@Override
	public Mono<Route> findRoute(String origin, String destination) {
		return Mono.defer(() -> {
			var from = CountryCode.of(origin);
			var to = CountryCode.of(destination);
			return countryGateway.getCountryGraph()
				.flatMap(graph -> Mono.fromCallable(() -> graph.findRoute(from, to)));
		});
	}
}
