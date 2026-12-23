package com.lafamilia.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactTest {

    @Test
    fun aPhoneOnTheAccountIsAlwaysVerified() {
        val contact = Contact(phone = "+201000000001")
        assertTrue(contact.phoneVerified)
        assertTrue(contact.anyVerified)
        assertEquals(mapOf("emailVerified" to false, "phoneVerified" to true), Contact.flags(contact))
    }

    @Test
    fun anEmailWaitingForTheLinkGivesNoTick() {
        val contact = Contact(email = "omar@example.com", emailVerified = false)
        assertFalse(contact.anyVerified)
        assertEquals(mapOf("emailVerified" to false, "phoneVerified" to false), Contact.flags(contact))
    }

    @Test
    fun aVerifiedEmailGivesTheTick() {
        val contact = Contact(email = "sara@example.com", emailVerified = true)
        assertTrue(contact.anyVerified)
        assertEquals(true, Contact.flags(contact)["emailVerified"])
    }

    @Test
    fun verifiedWithNoEmailCountsForNothing() {
        assertFalse(Contact(email = null, emailVerified = true).anyVerified)
    }

    @Test
    fun othersSeeTheTickForEitherFlag() {
        assertTrue(Contact.isVerified(emailVerified = true, phoneVerified = null))
        assertTrue(Contact.isVerified(emailVerified = null, phoneVerified = true))
        assertFalse(Contact.isVerified(emailVerified = null, phoneVerified = false))
    }
}
