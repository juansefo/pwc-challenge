package com.pwc.domain.model;

import com.pwc.domain.exception.CountryNotFoundException;
import com.pwc.domain.exception.NoLandRouteException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

public final class CountryGraph {

    private final Map<CountryCode, List<CountryCode>> adjacency;

    public CountryGraph(Map<CountryCode, List<CountryCode>> adjacency) {
        this.adjacency = Map.copyOf(adjacency);
    }

    public boolean contains(CountryCode code) {
        return adjacency.containsKey(code);
    }

    public Route findRoute(CountryCode origin, CountryCode destination) {
        validate(origin);
        validate(destination);
        if (origin.equals(destination)) return new Route(List.of(origin));
        return bfs(origin, destination);
    }

    private void validate(CountryCode code) {
        if (!contains(code)) throw new CountryNotFoundException(code);
    }

    private Route bfs(CountryCode origin, CountryCode destination) {
        Map<CountryCode, CountryCode> parents = new HashMap<>();
        parents.put(origin, null);
        Deque<CountryCode> frontier = new ArrayDeque<>(List.of(origin));

        return Stream.generate(frontier::poll)
                .takeWhile(Objects::nonNull)
                .flatMap(current ->
                        adjacency.getOrDefault(current, List.of()).stream()
                                .filter(n -> !parents.containsKey(n))
                                .peek(n -> parents.put(n, current))
                                .peek(frontier::add)
                )
                .filter(destination::equals)
                .findFirst()
                .map(_ -> new Route(reconstructPath(parents, destination)))
                .orElseThrow(() -> new NoLandRouteException(origin, destination));
    }

    private List<CountryCode> reconstructPath(Map<CountryCode, CountryCode> parents, CountryCode destination) {
        return Stream.iterate(destination, Objects::nonNull, parents::get)
                .toList()
                .reversed();
    }
}
