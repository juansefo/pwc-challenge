package com.pwc.domain.model;

import com.pwc.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CountryCodeTest {

    @Test
    void acceptsValidCode() {
        var code =CountryCode.of("DEU");
        assertEquals("DEU", code.value());
    }

    @Test
    void normalisesLowerCaseToUpperCase() {
        assertEquals("DEU",CountryCode.of("deu").value());
    }

    @Test
    void normalisedMixedCase() {
        assertEquals("CZE",CountryCode.of("cZe").value());
    }

    @Test
    void stripsLeadingAndTrailingWhitespace() {
        assertEquals("DEU",CountryCode.of("  DEU  ").value());
    }

    @Test
    void throwsOnNull() {
        assertThrows(DomainException.class, () ->CountryCode.of(null));
    }

    @Test
    void throwsOnEmptyString() {
        assertThrows(DomainException.class, () ->CountryCode.of(""));
    }

    @Test
    void throwsOnBlankString() {
        assertThrows(DomainException.class, () ->CountryCode.of("   "));
    }

    @Test
    void equalityByValue() {
        assertEquals(CountryCode.of("DEU"),CountryCode.of("deu"));
    }

    @Test
    void inequalityOnDifferentCodes() {
        assertNotEquals(CountryCode.of("DEU"),CountryCode.of("FRA"));
    }

    @Test
    void toStringReturnsNormalisedValue() {
        assertEquals("DEU",CountryCode.of("deu").toString());
    }

    @Test
    void usableAsMapKey() {
        var map = new java.util.HashMap<CountryCode, String>();
        map.put(CountryCode.of("DEU"), "Germany");
        assertEquals("Germany", map.get(CountryCode.of("deu")));
    }

    @Test
    void tabAndNewlineAreConsideredBlank() {
        // isBlank() covers all Unicode whitespace, not just spaces
        assertThrows(DomainException.class, () ->CountryCode.of("\t\n"));
    }

    @Test
    void lengthIsNotEnforced() {
        // The VO validates presence only; graph membership is what determines validity
        assertDoesNotThrow(() ->CountryCode.of("X"));
        assertDoesNotThrow(() ->CountryCode.of("ABCDEF"));
    }
}
