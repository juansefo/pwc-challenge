package com.pwc.domain.model;

import com.pwc.domain.exception.DomainException;

import java.util.List;

public record Route(List<CountryCode> countries) {

    public Route {
        if (countries == null || countries.isEmpty()) {
            throw new DomainException("Route must contain at least one country");
        }
        countries = List.copyOf(countries);
    }
}
