package com.pwc.domain.model;

import com.pwc.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RouteTest {

    private static final CountryCode CZE =CountryCode.of("CZE");
    private static final CountryCode AUT =CountryCode.of("AUT");
    private static final CountryCode ITA =CountryCode.of("ITA");

    @Test
    void singleCountryRoute() {
        var route = new Route(List.of(CZE));
        assertEquals(1, route.countries().size());
        assertEquals(CZE, route.countries().getFirst());
    }

    @Test
    void multiCountryRoute() {
        var route = new Route(List.of(CZE, AUT, ITA));
        assertEquals(List.of(CZE, AUT, ITA), route.countries());
    }

    @Test
    void firstCountryIsOrigin() {
        var route = new Route(List.of(CZE, AUT, ITA));
        assertEquals(CZE, route.countries().getFirst());
    }

    @Test
    void lastCountryIsDestination() {
        var route = new Route(List.of(CZE, AUT, ITA));
        assertEquals(ITA, route.countries().getLast());
    }

    @Test
    void routeIsImmutable() {
        var route = new Route(List.of(CZE, AUT));
        assertThrows(UnsupportedOperationException.class,
                () -> route.countries().add(ITA));
    }

    @Test
    void mutatingSourceListDoesNotAffectRoute() {
        var source = new ArrayList<>(List.of(CZE, AUT));
        var route = new Route(source);
        source.add(ITA);
        assertEquals(2, route.countries().size());
    }

    @Test
    void twoCountryRoute() {
        var route = new Route(List.of(CZE, AUT));
        assertEquals(2, route.countries().size());
        assertEquals(CZE, route.countries().getFirst());
        assertEquals(AUT, route.countries().getLast());
    }

    @Test
    void throwsOnNullList() {
        assertThrows(DomainException.class, () -> new Route(null));
    }

    @Test
    void throwsOnEmptyList() {
        assertThrows(DomainException.class, () -> new Route(List.of()));
    }

    @Test
    void throwsOnListContainingNullElement() {
        // List.copyOf rejects null elements — surfaces as NullPointerException
        var withNull = new ArrayList<CountryCode>();
        withNull.add(CZE);
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> new Route(withNull));
    }
}
