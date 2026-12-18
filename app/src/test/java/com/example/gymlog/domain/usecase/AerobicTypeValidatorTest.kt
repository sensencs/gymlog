package com.example.gymlog.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AerobicTypeValidatorTest {
    @Test
    fun acceptsNewUniqueCustomNameTrimmed() {
        assertNull(AerobicTypeValidator.validate("  跳绳  ", listOf("跑步", "骑行")))
        assertNull(AerobicTypeValidator.validate("划船机", emptyList()))
    }

    @Test
    fun rejectsBlankOverlongAndDuplicateNamesIgnoringCase() {
        assertEquals(
            AerobicTypeValidationError.NAME_REQUIRED,
            AerobicTypeValidator.validate("   ", listOf("跑步")),
        )
        assertEquals(
            AerobicTypeValidationError.NAME_TOO_LONG,
            AerobicTypeValidator.validate("a".repeat(AerobicTypeValidator.MAX_NAME_LENGTH + 1), emptyList()),
        )
        assertEquals(
            AerobicTypeValidationError.NAME_DUPLICATE,
            AerobicTypeValidator.validate(" 跑步 ", listOf("跑步", "骑行")),
        )
        assertEquals(
            AerobicTypeValidationError.NAME_DUPLICATE,
            AerobicTypeValidator.validate("HIIT", listOf("hiit")),
        )
    }
}
