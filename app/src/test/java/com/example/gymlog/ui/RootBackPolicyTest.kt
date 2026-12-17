package com.example.gymlog.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RootBackPolicyTest {
    @Test
    fun rootBackGoesHomeFromOtherTabsAndIgnoresHomeWithoutFinishing() {
        assertNull(rootBackTargetPage(0))
        assertEquals(0, rootBackTargetPage(1))
        assertEquals(0, rootBackTargetPage(2))
    }
}
