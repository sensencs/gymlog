package com.example.gymlog.domain.usecase

import com.example.gymlog.domain.model.WeightCurvePoint
import com.example.gymlog.domain.model.WeightDailyAggregate
import com.example.gymlog.domain.model.WeightRecord
import com.example.gymlog.domain.repository.WeightRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class WeightDataLayerTest {
    private val fake = FakeWeightRepository()
    private val save = SaveWeightRecordUseCase(fake)
    private val delete = DeleteWeightRecordUseCase(fake)

    @Test
    fun weightCrudRangeLatestAndDailyAggregationWorkThroughRepository() = runBlocking {
        val jan1 = LocalDate.of(2026, 1, 1)
        val jan2 = LocalDate.of(2026, 1, 2)
        val jan10 = LocalDate.of(2026, 1, 10)
        val firstId = save(WeightRecord(date = jan1, weightKg = 70.0, note = "  晨起  "))
        val secondId = save(WeightRecord(date = jan2, weightKg = 72.0))
        val thirdId = save(WeightRecord(date = jan2, weightKg = 74.0))
        val lastId = save(WeightRecord(date = jan10, weightKg = 68.0))

        assertEquals("晨起", fake.getById(firstId)?.note)
        assertEquals(4, fake.observeAll().first().size)
        assertEquals(
            listOf(secondId, thirdId),
            fake.getRange(jan2, jan2).map { it.id },
        )

        val daily = fake.getDailyAggregates(jan1, jan2)
        assertEquals(2, daily.size)
        assertEquals(70.0, daily[0].averageWeightKg, 0.001)
        assertEquals(1, daily[0].entriesCount)
        assertEquals(73.0, daily[1].averageWeightKg, 0.001)
        assertEquals(2, daily[1].entriesCount)

        val latest = fake.getLatest()
        assertEquals(lastId, latest?.id)
        assertEquals(68.0, latest?.weightKg ?: 0.0, 0.001)

        save(WeightRecord(id = secondId, date = jan2, weightKg = 71.5, note = "更新"))
        assertEquals(71.5, fake.getById(secondId)?.weightKg ?: 0.0, 0.001)
        assertEquals("更新", fake.getById(secondId)?.note)
        assertEquals(72.75, fake.getDailyAggregates(jan2, jan2).single().averageWeightKg, 0.001)

        val curvePoints = ObserveWeightCurveUseCase(fake)(jan1, jan10).first()
        assertEquals(
            listOf(
                WeightCurvePoint(jan1, 70.0),
                WeightCurvePoint(jan2, 72.75),
                WeightCurvePoint(jan10, 68.0),
            ),
            curvePoints,
        )
        assertEquals(lastId, ObserveLatestWeightUseCase(fake)().first()?.id)

        delete(lastId)
        assertEquals(thirdId, fake.getLatest()?.id)
        assertEquals(3, fake.observeAll().first().size)
    }

    @Test
    fun invalidWeightIsRejectedBeforeHittingRepository() = runBlocking {
        try {
            save(WeightRecord(date = LocalDate.of(2026, 1, 1), weightKg = 0.0))
            fail("weight 0 should be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
        assertEquals(0, fake.observeAll().first().size)
    }
}

private class FakeWeightRepository : WeightRepository {
    private val records = MutableStateFlow<List<WeightRecord>>(emptyList())
    private var nextId = 1L

    private fun sorted(rows: List<WeightRecord>) =
        rows.sortedWith(compareBy<WeightRecord> { it.date }.thenBy { it.id })

    override fun observeAll(): Flow<List<WeightRecord>> = records.map(::sorted)

    override fun observeRange(startDate: LocalDate, endDate: LocalDate): Flow<List<WeightRecord>> =
        records.map { rows ->
            sorted(rows.filter { it.date in startDate..endDate })
        }

    override fun observeDailyAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<WeightDailyAggregate>> = records.map { rows ->
        aggregate(rows.filter { it.date in startDate..endDate })
    }

    override fun observeLatest(): Flow<WeightRecord?> =
        records.map { rows -> sorted(rows).lastOrNull() }

    override suspend fun getById(id: Long): WeightRecord? = records.value.firstOrNull { it.id == id }

    override suspend fun getRange(startDate: LocalDate, endDate: LocalDate): List<WeightRecord> =
        sorted(records.value.filter { it.date in startDate..endDate })

    override suspend fun getLatest(): WeightRecord? = sorted(records.value).lastOrNull()

    override suspend fun getDailyAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<WeightDailyAggregate> =
        aggregate(records.value.filter { it.date in startDate..endDate })

    override suspend fun insert(record: WeightRecord): Long {
        val id = nextId++
        records.value = records.value + record.copy(id = id)
        return id
    }

    override suspend fun update(record: WeightRecord) {
        records.value = records.value.map { if (it.id == record.id) record else it }
    }

    override suspend fun delete(id: Long) {
        records.value = records.value.filterNot { it.id == id }
    }

    private fun aggregate(rows: List<WeightRecord>): List<WeightDailyAggregate> =
        rows.groupBy { it.date }
            .toSortedMap()
            .map { (date, items) ->
                WeightDailyAggregate(
                    date = date,
                    averageWeightKg = items.sumOf { it.weightKg } / items.size,
                    entriesCount = items.size,
                )
            }
}
