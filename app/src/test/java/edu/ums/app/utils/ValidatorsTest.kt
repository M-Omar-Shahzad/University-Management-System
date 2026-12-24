package edu.ums.app.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun cnicValidation_acceptsValidFormatAndRejectsInvalid() {
        assertTrue(Validators.isValidCnic("35202-1234567-1"))
        assertFalse(Validators.isValidCnic("3520212345671"))
        assertFalse(Validators.isValidCnic("1234-1234567-1"))
    }

    @Test
    fun registrationNumberValidation_checksFormat() {
        assertTrue(Validators.isValidRegistrationNumber("CS-2026-001"))
        assertTrue(Validators.isValidRegistrationNumber("SE/2026/12"))
        assertFalse(Validators.isValidRegistrationNumber("A1"))
    }

    @Test
    fun dateValidation_acceptsValidIsoDateAndRejectsImpossible() {
        assertTrue(Validators.isValidDate("2004-05-19"))
        assertFalse(Validators.isValidDate("2004-02-31"))
        assertFalse(Validators.isValidDate("19-05-2004"))
    }

    @Test
    fun marksValidation_respectsBounds() {
        assertTrue(Validators.isValidMarks(30.0, 30.0))
        assertTrue(Validators.isValidMarks(0.0, 20.0))
        assertFalse(Validators.isValidMarks(-1.0, 50.0))
        assertFalse(Validators.isValidMarks(51.0, 50.0))
    }

    @Test
    fun phoneValidation_acceptsStandardNumbers() {
        assertTrue(Validators.isValidPhone("+923001234567"))
        assertTrue(Validators.isValidPhone("0300-1234567"))
        assertFalse(Validators.isValidPhone("12345"))
    }
}
