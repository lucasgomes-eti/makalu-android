package eti.lucasgomes.makalu.shared

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationRegexTest {

    @Test
    fun `email regex accepts a simple address`() {
        assertTrue("user@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex accepts subdomains, digits, underscores and hyphens`() {
        assertTrue("user_name-1@mail.example.co".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex accepts dots in the local part`() {
        assertTrue("john.doe@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex accepts plus addressing`() {
        assertTrue("john+food@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex accepts top level domains longer than four letters`() {
        assertTrue("john@example.online".matches(REGEX_EMAIL))
        assertTrue("john@example.museum".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects whitespace`() {
        assertFalse("john doe@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects more than one at sign`() {
        assertFalse("john@@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects consecutive dots in the domain`() {
        assertFalse("john@example..com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects dots at the start or end of the local part`() {
        assertFalse(".john@example.com".matches(REGEX_EMAIL))
        assertFalse("john.@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects consecutive dots in the local part`() {
        assertFalse("john..doe@example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects domain labels starting or ending with a hyphen`() {
        assertFalse("john@-example.com".matches(REGEX_EMAIL))
        assertFalse("john@example-.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex accepts hyphens inside domain labels`() {
        assertTrue("john@my-shop.example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects an address without at sign`() {
        assertFalse("user.example.com".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects an address without a top level domain`() {
        assertFalse("user@example".matches(REGEX_EMAIL))
    }

    @Test
    fun `email regex rejects an empty string`() {
        assertFalse("".matches(REGEX_EMAIL))
    }

    @Test
    fun `password regex accepts letters and digits`() {
        assertTrue("abc12345".matches(REGEX_PASSWORD))
    }

    @Test
    fun `password regex rejects letters only`() {
        assertFalse("abcdefgh".matches(REGEX_PASSWORD))
    }

    @Test
    fun `password regex rejects digits only`() {
        assertFalse("12345678".matches(REGEX_PASSWORD))
    }
}
