package com.example.gymlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MealTypeDefaultTest {
    @Test
    fun defaultForHourMapsTimeRangesToMeals() {
        assertEquals(MealType.SNACK, MealType.defaultForHour(3))
        assertEquals(MealType.BREAKFAST, MealType.defaultForHour(4))
        assertEquals(MealType.BREAKFAST, MealType.defaultForHour(9))
        assertEquals(MealType.LUNCH, MealType.defaultForHour(10))
        assertEquals(MealType.LUNCH, MealType.defaultForHour(14))
        assertEquals(MealType.DINNER, MealType.defaultForHour(15))
        assertEquals(MealType.DINNER, MealType.defaultForHour(20))
        assertEquals(MealType.SNACK, MealType.defaultForHour(21))
        assertEquals(MealType.SNACK, MealType.defaultForHour(0))
    }

    @Test
    fun defaultForHourNormalizesOutOfRangeHours() {
        assertEquals(MealType.SNACK, MealType.defaultForHour(-1))
        assertEquals(MealType.BREAKFAST, MealType.defaultForHour(28))
    }
}
