package com.example.gymlog.ui.calendar

import com.example.gymlog.data.local.DayActionOrderEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarActionOrderTest {
    private fun action(key: String, actualSets: Int = 0) = CalendarDayAction(
        key = key,
        actualSets = actualSets,
    )

    @Test
    fun savedUnifiedOrderOverridesFallbackAndKeepsUnsortedActionsAfter() {
        val actions = listOf(action("plan-1"), action("plan-2"), action("actual-9"))
        val orders = listOf(
            DayActionOrderEntity(date = 100L, actionKey = "actual-9", sortOrder = 0),
            DayActionOrderEntity(date = 100L, actionKey = "plan-1", sortOrder = 1),
            DayActionOrderEntity(date = 999L, actionKey = "plan-2", sortOrder = 0),
        )
        val result = applyDayActionOrder(actions, orders, dateEpochDay = 100L)
        assertEquals(listOf("actual-9", "plan-1", "plan-2"), result.map { it.key })
    }

    @Test
    fun noSavedOrderKeepsOriginalOrderAndNullDateReturnsSameList() {
        val actions = listOf(action("plan-1"), action("actual-9"))
        assertEquals(actions, applyDayActionOrder(actions, emptyList(), 100L))
        val orders = listOf(DayActionOrderEntity(date = 100L, actionKey = "actual-9", sortOrder = 0))
        assertEquals(actions, applyDayActionOrder(actions, orders, dateEpochDay = null))
    }
}
