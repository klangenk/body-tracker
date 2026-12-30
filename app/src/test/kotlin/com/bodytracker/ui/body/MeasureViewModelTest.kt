package com.bodytracker.ui.body

import com.bodytracker.data.BodySite
import com.bodytracker.data.SiteSelection
import com.bodytracker.ui.body.MeasureViewModel.Companion.nextSite
import com.bodytracker.ui.body.MeasureViewModel.Companion.parseCentimeters
import com.bodytracker.ui.body.MeasureViewModel.Companion.withSites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasureViewModelTest {

    @Test
    fun `next site skips the ones already saved and wraps around`() {
        val sites = SiteSelection().sites
        assertEquals(BodySite.UPPER_ARM, nextSite(BodySite.CHEST, sites, setOf(BodySite.CHEST)))
        assertEquals(BodySite.THIGH, nextSite(BodySite.WAIST, sites, setOf(BodySite.WAIST, BodySite.HIPS)))
        assertEquals(BodySite.CHEST, nextSite(BodySite.THIGH, sites, setOf(BodySite.THIGH)))
        assertNull(nextSite(BodySite.THIGH, sites, sites.toSet()))
    }

    @Test
    fun `next site only offers chosen ones`() {
        val sites = listOf(BodySite.UPPER_ARM_LEFT, BodySite.UPPER_ARM_RIGHT, BodySite.HIPS)
        assertEquals(BodySite.UPPER_ARM_RIGHT, nextSite(BodySite.UPPER_ARM_LEFT, sites, setOf(BodySite.UPPER_ARM_LEFT)))
        assertEquals(BodySite.HIPS, nextSite(BodySite.UPPER_ARM_RIGHT, sites, setOf(BodySite.UPPER_ARM_RIGHT)))
        assertNull(nextSite(BodySite.HIPS, sites, sites.toSet()))
    }

    @Test
    fun `changing the list keeps the selected site if possible`() {
        val state = MeasureState(true, true, SiteSelection().sites, selected = BodySite.UPPER_ARM)
        assertEquals(BodySite.UPPER_ARM, state.withSites(listOf(BodySite.CHEST, BodySite.UPPER_ARM)).selected)
        assertEquals(
            BodySite.UPPER_ARM_LEFT,
            state.withSites(SiteSelection(split = setOf(BodySite.UPPER_ARM)).sites).selected
        )
        assertEquals(BodySite.CHEST, state.withSites(listOf(BodySite.CHEST)).selected)
    }

    @Test
    fun `changing the list can finish or resume measuring`() {
        val state = MeasureState(true, true, SiteSelection().sites, selected = BodySite.WAIST, saved = setOf(BodySite.CHEST))
        val finished = state.withSites(listOf(BodySite.CHEST))
        assertNull(finished.selected)
        assertEquals(BodySite.HIPS, finished.withSites(listOf(BodySite.CHEST, BodySite.HIPS)).selected)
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
