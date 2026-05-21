package com.pwc.domain.model;

import com.pwc.domain.exception.DomainException;

public record CountryCode(String value) {

	public static CountryCode of(String value) {

		if (value == null || value.isBlank()) {
			throw new DomainException("Country code must not be blank");
		}
		return new CountryCode(value.strip().toUpperCase());
	}

	@Override
	public String toString() {
		return value;
	}
}
