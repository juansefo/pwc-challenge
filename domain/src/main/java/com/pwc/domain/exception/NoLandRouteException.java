package com.pwc.domain.exception;

import com.pwc.domain.model.CountryCode;

public class NoLandRouteException extends DomainException {

    public NoLandRouteException(CountryCode origin, CountryCode destination) {
        super("No land route found between " + origin + " and " + destination);
    }
}
