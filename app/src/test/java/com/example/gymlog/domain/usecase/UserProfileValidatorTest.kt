package com.example.gymlog.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileValidatorTest {
    @Test
    fun acceptsNameAgeAndDecimalHeightWeight() {
        val result = UserProfileValidator.validate(
            name = " 小红 ",
            ageText = "28",
            heightText = "165.5",
            weightText = "52,4",
        )
        assertTrue(result.isValid)
        assertEquals("小红", result.profile?.name)
        assertEquals(28, result.profile?.age)
        assertEquals(165.5, result.profile?.heightCm!!, 0.0001)
        assertEquals(52.4, result.profile?.weightKg!!, 0.0001)
    }

    @Test
    fun allFieldsAreOptionalAndBecomeNull() {
        val result = UserProfileValidator.validate("", "", "", "")
        assertTrue(result.isValid)
        assertNull(result.profile?.name)
        assertNull(result.profile?.age)
        assertNull(result.profile?.heightCm)
        assertNull(result.profile?.weightKg)
        assertTrue(result.profile?.isEmpty == true)
    }

    @Test
    fun invalidFieldsReturnFieldErrorsAndNoProfile() {
        val result = UserProfileValidator.validate(
            name = "a".repeat(31),
            ageText = "121",
            heightText = "5.5.5",
            weightText = "-2",
        )
        assertFalse(result.isValid)
        assertNull(result.profile)
        assertTrue(result.errors.name!!.contains("30"))
        assertTrue(result.errors.age!!.contains("1–120"))
        assertTrue(result.errors.height!!.contains("30–300"))
        assertTrue(result.errors.weight!!.contains("2–500"))
    }

    @Test
    fun boundaryValuesAreAccepted() {
        assertTrue(UserProfileValidator.validate("", "1", "30", "2").isValid)
        assertTrue(UserProfileValidator.validate("", "120", "300", "500").isValid)
        assertTrue(UserProfileValidator.validate("", "", "175.25", "70.5").isValid)
    }
}
