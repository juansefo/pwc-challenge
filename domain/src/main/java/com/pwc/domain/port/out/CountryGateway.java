package com.pwc.domain.port.out;

import com.pwc.domain.model.CountryGraph;
import reactor.core.publisher.Mono;

public interface CountryGateway {

    Mono<CountryGraph> getCountryGraph();
}
