package com.bodytracker.ui.body

import com.bodytracker.data.BodySite
import com.bodytracker.ui.body.MeasureViewModel.Companion.nextSite
import com.bodytracker.ui.body.MeasureViewModel.Companion.parseCentimeters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasureViewModelTest {

    @Test
    fun `next site skips the ones already saved and wraps around`() {
        assertEquals(BodySite.UPPER_ARM, nextSite(BodySite.CHEST, setOf(BodySite.CHEST)))
        assertEquals(BodySite.THIGH, nextSite(BodySite.WAIST, setOf(BodySite.WAIST, BodySite.HIPS)))
        assertEquals(BodySite.CHEST, nextSite(BodySite.THIGH, setOf(BodySite.THIGH)))
        assertNull(nextSite(BodySite.THIGH, BodySite.entries.toSet()))
    }

    @Test
    fun `manual entry accepts comma and point`() {
        assertEquals(805, parseCentimeters("80,5"))
        assertEquals(805, parseCentimeters(" 80.5 "))
        assertEquals(806, parseCentimeters("80.55"))
        assertEquals(100, parseCentimeters("10"))
        assertEquals(3000, parseCentimeters("300"))
    }

    @Test
    fun `manual entry rejects nonsense`() {
        listOf("", "abc", "9.9", "300.1", "-80", "8,0,5", "1e999").forEach { assertNull(it, parseCentimeters(it)) }
    }
}
