package com.pwc.infra.adapter.in.web.dto;

import com.pwc.domain.model.Route;

import java.util.List;

public record RouteResponse(List<String> route) {

    public static RouteResponse from(Route route) {
        return new RouteResponse(
                route.countries().stream()
                        .map(Object::toString)
                        .toList()
        );
    }
}
