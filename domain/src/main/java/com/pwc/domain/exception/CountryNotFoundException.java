package com.pwc.domain.exception;

import com.pwc.domain.model.CountryCode;

public class CountryNotFoundException extends DomainException {

    public CountryNotFoundException(CountryCode code) {
        super("Country not found: " + code);
    }
}
