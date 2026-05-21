package com.pwc.domain.model;

import com.pwc.domain.exception.CountryNotFoundException;
import com.pwc.domain.exception.NoLandRouteException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CountryGraphTest {

    private static CountryGraph graph;

    @BeforeAll
    static void loadGraph() throws IOException {
        graph = GraphFixture.load();
    }

    // ── contains ──────────────────────────────────────────────────────────────

    @Test
    void containsKnownCountry() {
        assertTrue(graph.contains(CountryCode.of("CZE")));
    }

    @Test
    void doesNotContainUnknownCountry() {
        assertFalse(graph.contains(CountryCode.of("XXX")));
    }

    // ── trivial: same origin and destination ──────────────────────────────────

    @Test
    void sameOriginAndDestinationReturnsSingleStop() {
        var route = graph.findRoute(CountryCode.of("CZE"),CountryCode.of("CZE"));
        assertEquals(List.of(CountryCode.of("CZE")), route.countries());
    }

    // ── happy-path routing ────────────────────────────────────────────────────

    @Test
    void directNeighbour() {
        // CZE borders AUT directly
        var route = graph.findRoute(CountryCode.of("CZE"),CountryCode.of("AUT"));
        assertEquals(List.of(CountryCode.of("CZE"),CountryCode.of("AUT")), route.countries());
    }

    @Test
    void twoHopRoute() {
        // CZE → AUT → ITA
        var route = graph.findRoute(CountryCode.of("CZE"),CountryCode.of("ITA"));
        assertEquals(
                List.of(CountryCode.of("CZE"),CountryCode.of("AUT"),CountryCode.of("ITA")),
                route.countries()
        );
    }

    @Test
    void threeHopRoute() {
        // CZE → AUT → ITA → SMR
        var route = graph.findRoute(CountryCode.of("CZE"),CountryCode.of("SMR"));
        assertEquals(
                List.of(
                       CountryCode.of("CZE"),
                       CountryCode.of("AUT"),
                       CountryCode.of("ITA"),
                       CountryCode.of("SMR")
                ),
                route.countries()
        );
    }

    @Test
    void routeAlwaysStartsAtOrigin() {
        var route = graph.findRoute(CountryCode.of("POL"),CountryCode.of("ITA"));
        assertEquals(CountryCode.of("POL"), route.countries().getFirst());
    }

    @Test
    void routeAlwaysEndsAtDestination() {
        var route = graph.findRoute(CountryCode.of("POL"),CountryCode.of("ITA"));
        assertEquals(CountryCode.of("ITA"), route.countries().getLast());
    }

    @Test
    void bfsReturnsShortestPath() {
        // CZE → FRA: shortest is [CZE, DEU, FRA] (2 hops via DEU)
        // longer alternative exists: [CZE, AUT, CHE, FRA] (3 hops)
        var route = graph.findRoute(CountryCode.of("CZE"),CountryCode.of("FRA"));
        assertEquals(3, route.countries().size());
        assertEquals(CountryCode.of("CZE"), route.countries().getFirst());
        assertEquals(CountryCode.of("DEU"), route.countries().get(1));
        assertEquals(CountryCode.of("FRA"), route.countries().getLast());
    }

    @Test
    void lowercaseInputIsNormalised() {
        var route = graph.findRoute(CountryCode.of("cze"),CountryCode.of("aut"));
        assertEquals(
                List.of(CountryCode.of("CZE"),CountryCode.of("AUT")),
                route.countries()
        );
    }

    @Test
    void unknownOriginThrowsCountryNotFoundException() {
        assertThrows(CountryNotFoundException.class,
                () -> graph.findRoute(CountryCode.of("XXX"),CountryCode.of("ITA")));
    }

    @Test
    void unknownDestinationThrowsCountryNotFoundException() {
        assertThrows(CountryNotFoundException.class,
                () -> graph.findRoute(CountryCode.of("CZE"),CountryCode.of("XXX")));
    }

    @Test
    void islandWithNoNeighboursThrowsNoLandRouteException() {
        // AUS has no land borders
        assertThrows(NoLandRouteException.class,
                () -> graph.findRoute(CountryCode.of("AUS"),CountryCode.of("CZE")));
    }

    @Test
    void twoIsolatedIslandsThrowsNoLandRouteException() {
        assertThrows(NoLandRouteException.class,
                () -> graph.findRoute(CountryCode.of("AUS"),CountryCode.of("JPN")));
    }

    @Test
    void continentToIsolatedIslandThrowsNoLandRouteException() {
        assertThrows(NoLandRouteException.class,
                () -> graph.findRoute(CountryCode.of("CZE"),CountryCode.of("JPN")));
    }

    @Test
    void bothCodesUnknownThrowsCountryNotFoundForOrigin() {
        // validate(origin) runs before validate(destination) — origin error surfaces first
        var ex = assertThrows(CountryNotFoundException.class,
                () -> graph.findRoute(CountryCode.of("XXX"),CountryCode.of("YYY")));
        assertTrue(ex.getMessage().contains("XXX"));
    }

    @Test
    void reverseRouteIsSymmetric() {
        // CZE → SMR was tested as [CZE, AUT, ITA, SMR]; the reverse must reconstruct correctly
        var route = graph.findRoute(CountryCode.of("SMR"),CountryCode.of("CZE"));
        assertEquals(
                List.of(
                       CountryCode.of("SMR"),
                       CountryCode.of("ITA"),
                       CountryCode.of("AUT"),
                       CountryCode.of("CZE")
                ),
                route.countries()
        );
    }

    @Test
    void emptyGraphThrowsCountryNotFoundForAnyCountry() {
        var emptyGraph = new CountryGraph(new HashMap<>());
        assertThrows(CountryNotFoundException.class,
                () -> emptyGraph.findRoute(CountryCode.of("CZE"),CountryCode.of("DEU")));
    }

    @Test
    void sameOriginAndDestinationOnEmptyGraphThrowsCountryNotFound() {
        // validate runs before the trivial-route check — unknown country is rejected even when origin == destination
        var emptyGraph = new CountryGraph(new HashMap<>());
        assertThrows(CountryNotFoundException.class,
                () -> emptyGraph.findRoute(CountryCode.of("CZE"),CountryCode.of("CZE")));
    }

    @Test
    void mutatingSourceMapAfterConstructionDoesNotAffectGraph() {
        var source = new HashMap<CountryCode, List<CountryCode>>();
        source.put(CountryCode.of("AAA"), List.of(CountryCode.of("BBB")));
        source.put(CountryCode.of("BBB"), List.of(CountryCode.of("AAA")));

        var isolatedGraph = new CountryGraph(source);
        source.clear();

        assertTrue(isolatedGraph.contains(CountryCode.of("AAA")));
        var route = isolatedGraph.findRoute(CountryCode.of("AAA"),CountryCode.of("BBB"));
        assertEquals(List.of(CountryCode.of("AAA"),CountryCode.of("BBB")), route.countries());
    }
}
