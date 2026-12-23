package com.lafamilia.app

import com.lafamilia.app.domain.PhoneRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phone numbers as people really type them, and the SMS code box. */
class PhoneRulesTest {

    private val egypt = PhoneRules.COUNTRIES.first()
    private val uk = PhoneRules.COUNTRIES.first { it.iso == "GB" }

    @Test
    fun egyptIsTheDefault() = assertEquals("+20", egypt.dialCode)

    @Test
    fun theLeadingZeroAndSpacesAreDropped() {
        assertEquals("+201000000001", PhoneRules.fullNumber(egypt, "0100 000 0001"))
        assertEquals("+201000000001", PhoneRules.fullNumber(egypt, "100-000-0001"))
    }

    @Test
    fun typingTheCountryCodeAgainStillWorks() {
        assertEquals("+201000000001", PhoneRules.fullNumber(egypt, "201000000001"))
        assertEquals("+201000000001", PhoneRules.fullNumber(egypt, "00201000000001"))
    }

    @Test
    fun anEgyptianMobileMustHaveTenDigitsStartingWithOne() {
        assertNull(PhoneRules.fullNumber(egypt, "0100 000"))
        assertNull(PhoneRules.fullNumber(egypt, "0200 000 0001"))
    }

    @Test
    fun otherCountriesAcceptOrdinaryLengths() {
        assertEquals("+447700900123", PhoneRules.fullNumber(uk, "07700 900123"))
        assertNull(PhoneRules.fullNumber(uk, "123"))
    }

    @Test
    fun numbersAreReadBackInGroups() {
        assertEquals("+20 100 000 0001", PhoneRules.pretty("+201000000001"))
    }

    @Test
    fun theCodeKeepsOnlySixDigits() {
        assertEquals("482913", PhoneRules.cleanCode("48 29-13 7"))
        assertTrue(PhoneRules.isCompleteCode("482913"))
        assertFalse(PhoneRules.isCompleteCode("4829"))
    }

    @Test
    fun countdownReadsLikeAClock() {
        assertEquals("0:45", PhoneRules.countdown(45))
        assertEquals("1:00", PhoneRules.countdown(60))
    }
}
