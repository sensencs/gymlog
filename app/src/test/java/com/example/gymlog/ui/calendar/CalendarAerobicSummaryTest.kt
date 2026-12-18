package com.example.gymlog.ui.calendar

import com.example.gymlog.domain.model.AerobicRecord
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarAerobicSummaryTest {
    private val month = YearMonth.of(2026, 12)
    private val dec18 = LocalDate.of(2026, 12, 18)
    private val dec19 = LocalDate.of(2026, 12, 19)
    private val dec20 = LocalDate.of(2026, 12, 20)

    @Test
    fun noAerobicRecordsProducesNoDayMarkers() {
        assertTrue(summarizeAerobicForMonth(month, emptyList()).isEmpty())
    }

    @Test
    fun aerobicSummariesGroupByDateCountDurationsTypesAndIgnoreOtherMonths() {
        val records = listOf(
            AerobicRecord(id = 1, date = dec18, type = "跑步", durationMinutes = 30),
            AerobicRecord(id = 2, date = dec19, type = "骑行", durationMinutes = 20),
            AerobicRecord(id = 3, date = dec19, type = "快走", durationMinutes = 25),
            AerobicRecord(id = 4, date = dec20, type = "跑步", durationMinutes = 30),
            AerobicRecord(id = 5, date = dec20, type = "跑步", durationMinutes = 15),
            AerobicRecord(id = 6, date = LocalDate.of(2026, 11, 30), type = "游泳", durationMinutes = 60),
        )
        val summaries = summarizeAerobicForMonth(month, records)
        assertEquals(setOf(dec18, dec19, dec20), summaries.keys)
        assertEquals("跑步 30分", summaries[dec18])
        assertEquals("有氧 2项 45分", summaries[dec19])
        assertEquals("跑步 45分", summaries[dec20])
        assertTrue(summaries.values.none { it.contains("游泳") })
    }

    @Test
    fun selectedDateOnlyReturnsThatDaysAerobicRecordsSortedById() {
        val records = listOf(
            AerobicRecord(id = 9, date = dec19, type = "快走", durationMinutes = 25),
            AerobicRecord(id = 2, date = dec19, type = "骑行", durationMinutes = 20),
            AerobicRecord(id = 4, date = dec20, type = "跑步", durationMinutes = 30),
            AerobicRecord(id = 1, date = dec18, type = "跑步", durationMinutes = 30),
        )
        val selected = aerobicRecordsForDate(records, dec19)
        assertEquals(listOf(2L, 9L), selected.map { it.id })
        assertEquals(listOf("骑行", "快走"), selected.map { it.type })
        assertTrue(aerobicRecordsForDate(records, LocalDate.of(2026, 12, 21)).isEmpty())
    }
}
