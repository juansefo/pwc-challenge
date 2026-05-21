package com.pwc.infra.config;

import com.pwc.application.service.RoutingService;
import com.pwc.domain.port.in.RoutingUseCase;
import com.pwc.domain.port.out.CountryGateway;
import com.pwc.infra.adapter.out.http.CountryHttpAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class BeanConfig {

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    @Bean
    public CountryGateway countryGateway(WebClient webClient) {
        return new CountryHttpAdapter(webClient);
    }

    @Bean
    public RoutingUseCase routingUseCase(CountryGateway countryGateway) {
        return new RoutingService(countryGateway);
    }
}
