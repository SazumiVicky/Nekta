package com.sazumi.nekta

import com.sazumi.nekta.data.Area
import com.sazumi.nekta.data.PadSide
import com.sazumi.nekta.data.ScreenMap
import com.sazumi.nekta.data.brokenAreas
import com.sazumi.nekta.data.buttonOnTop
import com.sazumi.nekta.data.describeMap
import com.sazumi.nekta.data.placeAway
import com.sazumi.nekta.data.placePanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenMapTest {
    private fun map(sazumi_works: (Int, Int) -> Boolean) = ScreenMap(
        6, 13, (0 until 78).joinToString("") { if (sazumi_works(it % 6, it / 6)) "1" else "0" }
    )

    private val sazumi_bottom_works = map { _, sazumi_row -> sazumi_row >= 6 }
    private val sazumi_top_works = map { _, sazumi_row -> sazumi_row < 6 }
    private val sazumi_left_works = map { sazumi_column, _ -> sazumi_column < 3 }

    @Test
    fun untestedScreenUsesBottom() {
        val sazumi_place = placePanel(null, PadSide.Auto, 390f, 844f, 356f)
        assertEquals(Area(0f, 488f, 390f, 844f), sazumi_place.sazumi_area)
        assertEquals(PadSide.Bottom, sazumi_place.sazumi_edge)
        assertFalse(sazumi_place.sazumi_compact)
    }

    @Test
    fun panelStaysOnWorkingHalf() {
        val sazumi_low = placePanel(sazumi_bottom_works, PadSide.Auto, 390f, 844f, 356f)
        assertEquals(PadSide.Bottom, sazumi_low.sazumi_edge)
        assertEquals(844f, sazumi_low.sazumi_area.sazumi_bottom, 0.5f)
        val sazumi_high = placePanel(sazumi_top_works, PadSide.Auto, 390f, 844f, 356f)
        assertEquals(PadSide.Top, sazumi_high.sazumi_edge)
        assertEquals(0f, sazumi_high.sazumi_area.sazumi_top, 0.5f)
        val sazumi_side = placePanel(sazumi_left_works, PadSide.Auto, 390f, 844f, 356f)
        assertEquals(0f, sazumi_side.sazumi_area.sazumi_left, 0.5f)
        assertEquals(195f, sazumi_side.sazumi_area.sazumi_right, 0.5f)
        assertTrue(sazumi_side.sazumi_compact)
    }

    @Test
    fun landscapeUsesTheSide() {
        val sazumi_place = placePanel(null, PadSide.Auto, 844f, 390f, 356f)
        assertEquals(PadSide.Right, sazumi_place.sazumi_edge)
        assertEquals(844f, sazumi_place.sazumi_area.sazumi_right, 0.5f)
        val sazumi_turned = placePanel(sazumi_bottom_works.rotated(3), PadSide.Auto, 844f, 390f, 356f)
        assertEquals(PadSide.Left, sazumi_turned.sazumi_edge)
    }

    @Test
    fun chosenSideIsRespected() {
        assertEquals(PadSide.Top, placePanel(null, PadSide.Top, 390f, 844f, 356f).sazumi_edge)
        assertEquals(0f, placePanel(null, PadSide.Left, 390f, 844f, 356f).sazumi_area.sazumi_left, 0.5f)
        assertEquals(390f, placePanel(null, PadSide.Right, 390f, 844f, 356f).sazumi_area.sazumi_right, 0.5f)
        val sazumi_broken = placePanel(sazumi_bottom_works, PadSide.Top, 390f, 844f, 356f)
        assertTrue(sazumi_broken.sazumi_area.sazumi_top >= 0f)
    }

    @Test
    fun panelMovesAwayFromTarget() {
        val sazumi_free = placeAway(null, 390f, 844f, 356f, 200f, 600f)
        assertEquals(PadSide.Top, sazumi_free?.sazumi_edge)
        val sazumi_half = placeAway(sazumi_bottom_works, 390f, 844f, 356f, 60f, 600f)
        assertNotNull(sazumi_half)
        assertEquals(PadSide.Right, sazumi_half!!.sazumi_edge)
        assertFalse(sazumi_half.sazumi_area.contains(60f, 600f))
        val sazumi_small = map { _, sazumi_row -> sazumi_row == 12 }
        assertNull(placeAway(sazumi_small, 390f, 844f, 356f, 60f, 800f))
    }

    @Test
    fun rotationReturnsToStart() {
        val sazumi_map = map { sazumi_column, sazumi_row -> sazumi_column == 0 && sazumi_row < 3 }
        val sazumi_turned = sazumi_map.rotated(1)
        assertEquals(13, sazumi_turned.sazumi_columns)
        assertTrue(sazumi_turned.works(0, 5))
        assertTrue(sazumi_turned.works(2, 5))
        assertFalse(sazumi_turned.works(0, 0))
        assertEquals(sazumi_map, sazumi_turned.rotated(3))
        assertEquals(sazumi_map, sazumi_map.rotated(4))
    }

    @Test
    fun savedMapIsRestored() {
        assertEquals(sazumi_bottom_works, ScreenMap.decode(sazumi_bottom_works.encode()))
        assertNull(ScreenMap.decode(null))
        assertNull(ScreenMap.decode("6,13,01"))
        assertNull(ScreenMap.decode("6,13," + "0".repeat(78)))
    }

    @Test
    fun mapIsDescribed() {
        assertEquals("Screen not tested yet", describeMap(null))
        assertEquals("The whole screen responds", describeMap(ScreenMap.full()))
        assertEquals("Top half not responding", describeMap(sazumi_bottom_works))
        assertEquals("Bottom half not responding", describeMap(sazumi_top_works))
        assertEquals("Right half not responding", describeMap(sazumi_left_works))
        assertEquals("1% not responding", describeMap(map { sazumi_column, sazumi_row -> sazumi_column + sazumi_row > 0 }))
    }

    @Test
    fun mainButtonAvoidsBrokenBottom() {
        assertFalse(buttonOnTop(null))
        assertFalse(buttonOnTop(sazumi_bottom_works))
        assertTrue(buttonOnTop(sazumi_top_works))
    }

    @Test
    fun brokenCellsAreMerged() {
        val sazumi_areas = brokenAreas(sazumi_bottom_works)
        assertEquals(1, sazumi_areas.size)
        assertEquals(6f / 13f, sazumi_areas.first().sazumi_bottom, 0.001f)
        assertTrue(brokenAreas(sazumi_bottom_works, listOf(Area(0f, 0f, 1f, 1f))).isEmpty())
    }
}
