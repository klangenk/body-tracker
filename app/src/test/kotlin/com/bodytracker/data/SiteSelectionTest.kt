package com.bodytracker.data

import com.bodytracker.data.BodySite.CHEST
import com.bodytracker.data.BodySite.HIPS
import com.bodytracker.data.BodySite.THIGH
import com.bodytracker.data.BodySite.THIGH_LEFT
import com.bodytracker.data.BodySite.THIGH_RIGHT
import com.bodytracker.data.BodySite.UPPER_ARM
import com.bodytracker.data.BodySite.UPPER_ARM_LEFT
import com.bodytracker.data.BodySite.UPPER_ARM_RIGHT
import com.bodytracker.data.BodySite.WAIST
import org.junit.Assert.assertEquals
import org.junit.Test

class SiteSelectionTest {

    @Test
    fun `measures every part as a whole by default`() {
        assertEquals(listOf(CHEST, UPPER_ARM, WAIST, HIPS, THIGH), SiteSelection().sites)
    }

    @Test
    fun `split parts are replaced by their sides`() {
        assertEquals(
            listOf(UPPER_ARM_LEFT, UPPER_ARM_RIGHT, WAIST, THIGH),
            SiteSelection(chosen = setOf(THIGH, WAIST, UPPER_ARM), split = setOf(UPPER_ARM)).sites
        )
    }

    @Test
    fun `parts that aren't chosen are left out even if split`() {
        assertEquals(listOf(CHEST), SiteSelection(chosen = setOf(CHEST), split = setOf(THIGH)).sites)
        assertEquals(
            listOf(CHEST, THIGH_LEFT, THIGH_RIGHT),
            SiteSelection(chosen = setOf(CHEST, THIGH), split = setOf(THIGH)).sites
        )
    }
}
