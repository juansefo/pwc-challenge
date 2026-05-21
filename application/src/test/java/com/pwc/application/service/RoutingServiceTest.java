package com.pwc.application.service;

import com.pwc.domain.exception.CountryNotFoundException;
import com.pwc.domain.exception.DomainException;
import com.pwc.domain.exception.NoLandRouteException;
import com.pwc.domain.model.CountryCode;
import com.pwc.domain.model.CountryGraph;
import com.pwc.domain.model.Route;
import com.pwc.domain.port.out.CountryGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RoutingServiceTest {

    /*
     * Fixture graph:
     *   CZE ── AUT ── ITA
     *    └── DEU
     *   AUS  (island, no borders)
     */
    private static final CountryGraph GRAPH = buildGraph();

    private RoutingService service;

    @BeforeEach
    void setUp() {
        service = new RoutingService(gatewayOf(GRAPH));
    }

    // ── happy path ─────────────────────────────────────────────────────────────

    @Test
    void directNeighbourReturnsOneHopRoute() {
        StepVerifier.create(service.findRoute("CZE", "AUT"))
                .assertNext(route -> assertEquals(
                        List.of(cc("CZE"), cc("AUT")),
                        route.countries()))
                .verifyComplete();
    }

    @Test
    void multiHopRouteReturnsFullPath() {
        StepVerifier.create(service.findRoute("CZE", "ITA"))
                .assertNext(route -> assertEquals(
                        List.of(cc("CZE"), cc("AUT"), cc("ITA")),
                        route.countries()))
                .verifyComplete();
    }

    @Test
    void sameOriginAndDestinationReturnsSingleStop() {
        StepVerifier.create(service.findRoute("DEU", "DEU"))
                .assertNext(route -> assertEquals(List.of(cc("DEU")), route.countries()))
                .verifyComplete();
    }

    @Test
    void routeFirstElementIsAlwaysOrigin() {
        StepVerifier.create(service.findRoute("CZE", "ITA"))
                .assertNext(route -> assertEquals(cc("CZE"), route.countries().getFirst()))
                .verifyComplete();
    }

    @Test
    void routeLastElementIsAlwaysDestination() {
        StepVerifier.create(service.findRoute("CZE", "ITA"))
                .assertNext(route -> assertEquals(cc("ITA"), route.countries().getLast()))
                .verifyComplete();
    }

    @Test
    void resultMonoEmitsExactlyOneRoute() {
        StepVerifier.create(service.findRoute("CZE", "AUT"))
                .expectNextCount(1)
                .verifyComplete();
    }

    // ── input normalisation ────────────────────────────────────────────────────

    @Test
    void lowercaseOriginAndDestinationAreNormalised() {
        StepVerifier.create(service.findRoute("cze", "aut"))
                .assertNext(route -> assertEquals(
                        List.of(cc("CZE"), cc("AUT")),
                        route.countries()))
                .verifyComplete();
    }

    @Test
    void whitespaceAroundCodesIsStripped() {
        StepVerifier.create(service.findRoute("  CZE  ", "  AUT  "))
                .assertNext(route -> assertEquals(
                        List.of(cc("CZE"), cc("AUT")),
                        route.countries()))
                .verifyComplete();
    }

    // ── invalid input: DomainException must arrive via onError, not a sync throw
    //    (Mono.defer guarantees VO creation errors are wrapped in Mono.error) ──

    @Test
    void blankOriginPropagatesDomainExceptionThroughMono() {
        StepVerifier.create(service.findRoute("", "AUT"))
                .expectError(DomainException.class)
                .verify();
    }

    @Test
    void nullOriginPropagatesDomainExceptionThroughMono() {
        StepVerifier.create(service.findRoute(null, "AUT"))
                .expectError(DomainException.class)
                .verify();
    }

    @Test
    void blankDestinationPropagatesDomainExceptionThroughMono() {
        StepVerifier.create(service.findRoute("CZE", "   "))
                .expectError(DomainException.class)
                .verify();
    }

    @Test
    void nullDestinationPropagatesDomainExceptionThroughMono() {
        StepVerifier.create(service.findRoute("CZE", null))
                .expectError(DomainException.class)
                .verify();
    }

    // ── domain errors from graph propagate through the reactive chain ──────────

    @Test
    void unknownOriginPropagatesCountryNotFoundException() {
        StepVerifier.create(service.findRoute("XXX", "AUT"))
                .expectError(CountryNotFoundException.class)
                .verify();
    }

    @Test
    void unknownDestinationPropagatesCountryNotFoundException() {
        StepVerifier.create(service.findRoute("CZE", "XXX"))
                .expectError(CountryNotFoundException.class)
                .verify();
    }

    @Test
    void islandWithNoLandBorderPropagatesNoLandRouteException() {
        StepVerifier.create(service.findRoute("AUS", "CZE"))
                .expectError(NoLandRouteException.class)
                .verify();
    }

    // ── gateway behaviour ──────────────────────────────────────────────────────

    @Test
    void gatewayErrorPropagatesUpstreamUnchanged() {
        var cause = new RuntimeException("network timeout");
        var errorService = new RoutingService(() -> Mono.error(cause));

        StepVerifier.create(errorService.findRoute("CZE", "AUT"))
                .expectErrorMatches(e -> e == cause)
                .verify();
    }

    @Test
    void gatewayIsNotInvokedBeforeSubscription() {
        var called = new AtomicBoolean(false);
        CountryGateway tracking = () -> {
            called.set(true);
            return Mono.just(GRAPH);
        };
        var lazyService = new RoutingService(tracking);

        // Build the Mono — gateway must not fire yet
        var mono = lazyService.findRoute("CZE", "AUT");
        assertFalse(called.get(), "gateway must not be called before subscription");

        // Subscribe — gateway must fire exactly now
        StepVerifier.create(mono).expectNextCount(1).verifyComplete();
        assertTrue(called.get(), "gateway must be called after subscription");
    }

    @Test
    void eachSubscriptionInvokesGatewayIndependently() {
        // RoutingService must not cache; caching is the gateway's responsibility
        var count = new AtomicInteger(0);
        CounterGateway counting = new CounterGateway(count, GRAPH);
        var countingService = new RoutingService(counting);

        var mono = countingService.findRoute("CZE", "AUT");
        StepVerifier.create(mono).expectNextCount(1).verifyComplete();
        StepVerifier.create(mono).expectNextCount(1).verifyComplete();

        assertEquals(2, count.get());
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private static CountryCode cc(String code) {
        return CountryCode.of(code);
    }

    private static CountryGateway gatewayOf(CountryGraph graph) {
        return () -> Mono.just(graph);
    }

    private static CountryGraph buildGraph() {
        var adj = new HashMap<CountryCode, List<CountryCode>>();
        adj.put(cc("CZE"), List.of(cc("AUT"), cc("DEU")));
        adj.put(cc("AUT"), List.of(cc("CZE"), cc("ITA")));
        adj.put(cc("DEU"), List.of(cc("CZE")));
        adj.put(cc("ITA"), List.of(cc("AUT")));
        adj.put(cc("AUS"), List.of());
        return new CountryGraph(adj);
    }

    // Explicit class (not lambda) so AtomicInteger can be captured without effectively-final constraint
    private record CounterGateway(AtomicInteger count, CountryGraph graph) implements CountryGateway {
        @Override
        public Mono<CountryGraph> getCountryGraph() {
            count.incrementAndGet();
            return Mono.just(graph);
        }
    }
}
