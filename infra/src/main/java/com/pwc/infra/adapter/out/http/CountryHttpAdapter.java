package com.pwc.infra.adapter.out.http;

import com.pwc.domain.model.CountryCode;
import com.pwc.domain.model.CountryGraph;
import com.pwc.domain.port.out.CountryGateway;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

public class CountryHttpAdapter implements CountryGateway {

    private static final String COUNTRIES_URL =
            "https://raw.githubusercontent.com/mledoze/countries/master/countries.json";

    private final Mono<CountryGraph> cachedGraph;

    public CountryHttpAdapter(WebClient webClient) {
        this.cachedGraph = webClient.get()
                .uri(COUNTRIES_URL)
                .exchangeToFlux(response ->
                        response.mutate()
                                .headers(h -> h.setContentType(MediaType.APPLICATION_JSON))
                                .build()
                                .bodyToFlux(CountryApiDto.class)
                )
                .filter(dto -> dto.cca3() != null && !dto.cca3().isBlank())
                .collectMap(
                        dto -> CountryCode.of(dto.cca3()),
                        dto -> dto.borders() != null
                                ? dto.borders().stream().map(CountryCode::of).toList()
                                : List.<CountryCode>of()
                )
                .map(CountryGraph::new)
                .cache();
    }

    @Override
    public Mono<CountryGraph> getCountryGraph() {
        return cachedGraph;
    }
}
