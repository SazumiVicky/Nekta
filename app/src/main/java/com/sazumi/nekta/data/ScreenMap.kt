package com.sazumi.nekta.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PadSide { Auto, Bottom, Top, Left, Right }

data class Area(
    val sazumi_left: Float,
    val sazumi_top: Float,
    val sazumi_right: Float,
    val sazumi_bottom: Float
) {
    val sazumi_width get() = sazumi_right - sazumi_left
    val sazumi_height get() = sazumi_bottom - sazumi_top

    fun contains(sazumi_x: Float, sazumi_y: Float, sazumi_margin: Float = 0f) =
        sazumi_x > sazumi_left - sazumi_margin && sazumi_x < sazumi_right + sazumi_margin &&
            sazumi_y > sazumi_top - sazumi_margin && sazumi_y < sazumi_bottom + sazumi_margin

    fun overlaps(sazumi_other: Area) =
        sazumi_left < sazumi_other.sazumi_right && sazumi_right > sazumi_other.sazumi_left &&
            sazumi_top < sazumi_other.sazumi_bottom && sazumi_bottom > sazumi_other.sazumi_top

    fun scaled(sazumi_x: Float, sazumi_y: Float) =
        Area(sazumi_left * sazumi_x, sazumi_top * sazumi_y, sazumi_right * sazumi_x, sazumi_bottom * sazumi_y)
}

data class Placement(val sazumi_area: Area, val sazumi_edge: PadSide, val sazumi_compact: Boolean)

data class ScreenMap(val sazumi_columns: Int, val sazumi_rows: Int, val sazumi_cells: String) {
    val sazumi_percent get() = (sazumi_cells.count { it == '1' } * 100f / sazumi_cells.length).roundToInt()

    fun works(sazumi_column: Int, sazumi_row: Int) =
        sazumi_cells[sazumi_row * sazumi_columns + sazumi_column] == '1'

    fun rotated(sazumi_turns: Int): ScreenMap {
        var sazumi_map = this
        repeat(sazumi_turns.mod(4)) {
            val sazumi_old = sazumi_map
            val sazumi_text = StringBuilder()
            for (sazumi_row in 0 until sazumi_old.sazumi_columns) {
                for (sazumi_column in 0 until sazumi_old.sazumi_rows) {
                    val sazumi_works = sazumi_old.works(sazumi_old.sazumi_columns - 1 - sazumi_row, sazumi_column)
                    sazumi_text.append(if (sazumi_works) '1' else '0')
                }
            }
            sazumi_map = ScreenMap(sazumi_old.sazumi_rows, sazumi_old.sazumi_columns, sazumi_text.toString())
        }
        return sazumi_map
    }

    fun encode() = "$sazumi_columns,$sazumi_rows,$sazumi_cells"

    companion object {
        fun full(sazumi_columns: Int = 6, sazumi_rows: Int = 13) =
            ScreenMap(sazumi_columns, sazumi_rows, "1".repeat(sazumi_columns * sazumi_rows))

        fun decode(sazumi_text: String?): ScreenMap? {
            val sazumi_parts = sazumi_text?.split(",") ?: return null
            if (sazumi_parts.size != 3) return null
            val sazumi_columns = sazumi_parts[0].toIntOrNull() ?: return null
            val sazumi_rows = sazumi_parts[1].toIntOrNull() ?: return null
            if (sazumi_columns < 1 || sazumi_rows < 1) return null
            if (sazumi_parts[2].length != sazumi_columns * sazumi_rows || '1' !in sazumi_parts[2]) return null
            return ScreenMap(sazumi_columns, sazumi_rows, sazumi_parts[2])
        }
    }
}

fun gridSize(sazumi_width: Float, sazumi_height: Float): Pair<Int, Int> {
    if (min(sazumi_width, sazumi_height) < 600f) {
        return if (sazumi_width <= sazumi_height) 6 to 13 else 13 to 6
    }
    return (sazumi_width / 65f).roundToInt().coerceIn(6, 24) to (sazumi_height / 65f).roundToInt().coerceIn(6, 24)
}

private data class Zone(val sazumi_left: Int, val sazumi_top: Int, val sazumi_right: Int, val sazumi_bottom: Int)

private fun columnsFor(sazumi_map: ScreenMap, sazumi_side: PadSide) = when (sazumi_side) {
    PadSide.Left -> 0 until (sazumi_map.sazumi_columns + 1) / 2
    PadSide.Right -> sazumi_map.sazumi_columns / 2 until sazumi_map.sazumi_columns
    else -> 0 until sazumi_map.sazumi_columns
}

private fun rowsFor(sazumi_map: ScreenMap, sazumi_side: PadSide) = when (sazumi_side) {
    PadSide.Top -> 0 until (sazumi_map.sazumi_rows + 1) / 2
    PadSide.Bottom -> sazumi_map.sazumi_rows / 2 until sazumi_map.sazumi_rows
    else -> 0 until sazumi_map.sazumi_rows
}

private fun largestZone(sazumi_map: ScreenMap, sazumi_side: PadSide): Zone? {
    val sazumi_columns = columnsFor(sazumi_map, sazumi_side)
    val sazumi_rows = rowsFor(sazumi_map, sazumi_side)
    var sazumi_best: Zone? = null
    var sazumi_best_size = 0
    for (sazumi_top in sazumi_rows) {
        val sazumi_open = BooleanArray(sazumi_map.sazumi_columns) { it in sazumi_columns }
        for (sazumi_bottom in sazumi_top..sazumi_rows.last) {
            var sazumi_run = 0
            for (sazumi_column in sazumi_columns) {
                sazumi_open[sazumi_column] = sazumi_open[sazumi_column] && sazumi_map.works(sazumi_column, sazumi_bottom)
                sazumi_run = if (sazumi_open[sazumi_column]) sazumi_run + 1 else 0
                val sazumi_size = sazumi_run * (sazumi_bottom - sazumi_top + 1)
                if (sazumi_size > 0 && sazumi_size >= sazumi_best_size) {
                    sazumi_best_size = sazumi_size
                    sazumi_best = Zone(
                        sazumi_column - sazumi_run + 1, sazumi_top, sazumi_column + 1, sazumi_bottom + 1
                    )
                }
            }
        }
    }
    return sazumi_best
}

private fun placeIn(
    sazumi_map: ScreenMap,
    sazumi_zone: Zone,
    sazumi_side: PadSide,
    sazumi_width: Float,
    sazumi_height: Float,
    sazumi_wanted: Float
): Placement {
    val sazumi_area = Area(
        sazumi_zone.sazumi_left * sazumi_width / sazumi_map.sazumi_columns,
        sazumi_zone.sazumi_top * sazumi_height / sazumi_map.sazumi_rows,
        sazumi_zone.sazumi_right * sazumi_width / sazumi_map.sazumi_columns,
        sazumi_zone.sazumi_bottom * sazumi_height / sazumi_map.sazumi_rows
    )
    val sazumi_beside = sazumi_side == PadSide.Left || sazumi_side == PadSide.Right ||
        (sazumi_side == PadSide.Auto && sazumi_wanted > sazumi_height * 0.6f)
    val sazumi_edge = when {
        sazumi_side != PadSide.Auto -> sazumi_side
        sazumi_beside ->
            if (sazumi_zone.sazumi_left == 0 && sazumi_zone.sazumi_right < sazumi_map.sazumi_columns) PadSide.Left
            else PadSide.Right
        sazumi_zone.sazumi_top == 0 && sazumi_zone.sazumi_bottom < sazumi_map.sazumi_rows -> PadSide.Top
        else -> PadSide.Bottom
    }
    val sazumi_wide = if (sazumi_beside) min(360f, sazumi_width * 0.5f) else 560f
    val sazumi_tall = if (sazumi_beside) max(sazumi_wanted, 420f) else min(sazumi_wanted, sazumi_height * 0.55f)
    val sazumi_panel_width = min(sazumi_area.sazumi_width, sazumi_wide).coerceAtLeast(min(168f, sazumi_width))
    val sazumi_panel_height = min(sazumi_area.sazumi_height, sazumi_tall).coerceAtLeast(min(152f, sazumi_height))
    val sazumi_left = when (sazumi_edge) {
        PadSide.Left -> sazumi_area.sazumi_left
        PadSide.Right -> sazumi_area.sazumi_right - sazumi_panel_width
        else -> (sazumi_area.sazumi_left + sazumi_area.sazumi_right - sazumi_panel_width) / 2
    }.coerceIn(0f, sazumi_width - sazumi_panel_width)
    val sazumi_top = when (sazumi_edge) {
        PadSide.Top -> sazumi_area.sazumi_top
        else -> sazumi_area.sazumi_bottom - sazumi_panel_height
    }.coerceIn(0f, sazumi_height - sazumi_panel_height)
    return Placement(
        Area(sazumi_left, sazumi_top, sazumi_left + sazumi_panel_width, sazumi_top + sazumi_panel_height),
        sazumi_edge,
        sazumi_panel_width < 300f || sazumi_panel_height < 300f
    )
}

fun placePanel(
    sazumi_map: ScreenMap?,
    sazumi_side: PadSide,
    sazumi_width: Float,
    sazumi_height: Float,
    sazumi_wanted: Float
): Placement {
    val sazumi_size = gridSize(sazumi_width, sazumi_height)
    val sazumi_grid = sazumi_map ?: ScreenMap.full(sazumi_size.first, sazumi_size.second)
    val sazumi_columns = columnsFor(sazumi_grid, sazumi_side)
    val sazumi_rows = rowsFor(sazumi_grid, sazumi_side)
    val sazumi_zone = largestZone(sazumi_grid, sazumi_side)
        ?: Zone(sazumi_columns.first, sazumi_rows.first, sazumi_columns.last + 1, sazumi_rows.last + 1)
    return placeIn(sazumi_grid, sazumi_zone, sazumi_side, sazumi_width, sazumi_height, sazumi_wanted)
}

fun placeAway(
    sazumi_map: ScreenMap?,
    sazumi_width: Float,
    sazumi_height: Float,
    sazumi_wanted: Float,
    sazumi_x: Float,
    sazumi_y: Float
): Placement? {
    val sazumi_size = gridSize(sazumi_width, sazumi_height)
    val sazumi_grid = sazumi_map ?: ScreenMap.full(sazumi_size.first, sazumi_size.second)
    return listOf(PadSide.Bottom, PadSide.Top, PadSide.Left, PadSide.Right)
        .mapNotNull { sazumi_side ->
            val sazumi_zone = largestZone(sazumi_grid, sazumi_side) ?: return@mapNotNull null
            val sazumi_cell_width = sazumi_width / sazumi_grid.sazumi_columns
            val sazumi_cell_height = sazumi_height / sazumi_grid.sazumi_rows
            if ((sazumi_zone.sazumi_right - sazumi_zone.sazumi_left) * sazumi_cell_width < 150f) return@mapNotNull null
            if ((sazumi_zone.sazumi_bottom - sazumi_zone.sazumi_top) * sazumi_cell_height < 150f) return@mapNotNull null
            placeIn(sazumi_grid, sazumi_zone, sazumi_side, sazumi_width, sazumi_height, sazumi_wanted)
        }
        .filterNot { it.sazumi_area.contains(sazumi_x, sazumi_y, 28f) }
        .maxByOrNull { it.sazumi_area.sazumi_width * it.sazumi_area.sazumi_height }
}

fun brokenAreas(sazumi_map: ScreenMap, sazumi_keep: List<Area> = emptyList()): List<Area> {
    val sazumi_columns = sazumi_map.sazumi_columns
    val sazumi_rows = sazumi_map.sazumi_rows
    fun cells(sazumi_left: Int, sazumi_top: Int, sazumi_right: Int, sazumi_bottom: Int) = Area(
        sazumi_left.toFloat() / sazumi_columns,
        sazumi_top.toFloat() / sazumi_rows,
        sazumi_right.toFloat() / sazumi_columns,
        sazumi_bottom.toFloat() / sazumi_rows
    )
    val sazumi_open = BooleanArray(sazumi_columns * sazumi_rows) { sazumi_index ->
        val sazumi_column = sazumi_index % sazumi_columns
        val sazumi_row = sazumi_index / sazumi_columns
        val sazumi_cell = cells(sazumi_column, sazumi_row, sazumi_column + 1, sazumi_row + 1)
        !sazumi_map.works(sazumi_column, sazumi_row) && sazumi_keep.none { it.overlaps(sazumi_cell) }
    }
    val sazumi_areas = mutableListOf<Area>()
    for (sazumi_row in 0 until sazumi_rows) {
        for (sazumi_column in 0 until sazumi_columns) {
            if (!sazumi_open[sazumi_row * sazumi_columns + sazumi_column]) continue
            var sazumi_right = sazumi_column
            while (sazumi_right < sazumi_columns && sazumi_open[sazumi_row * sazumi_columns + sazumi_right]) sazumi_right++
            var sazumi_bottom = sazumi_row + 1
            while (sazumi_bottom < sazumi_rows &&
                (sazumi_column until sazumi_right).all { sazumi_open[sazumi_bottom * sazumi_columns + it] }
            ) sazumi_bottom++
            for (sazumi_y in sazumi_row until sazumi_bottom) {
                for (sazumi_x in sazumi_column until sazumi_right) sazumi_open[sazumi_y * sazumi_columns + sazumi_x] = false
            }
            sazumi_areas += cells(sazumi_column, sazumi_row, sazumi_right, sazumi_bottom)
        }
    }
    return sazumi_areas
}

private fun brokenShare(sazumi_map: ScreenMap, sazumi_columns: IntRange, sazumi_rows: IntRange): Float {
    var sazumi_broken = 0
    for (sazumi_row in sazumi_rows) {
        for (sazumi_column in sazumi_columns) if (!sazumi_map.works(sazumi_column, sazumi_row)) sazumi_broken++
    }
    return sazumi_broken.toFloat() / (sazumi_columns.count() * sazumi_rows.count())
}

fun describeMap(sazumi_map: ScreenMap?): String {
    if (sazumi_map == null) return "Screen not tested yet"
    if ('0' !in sazumi_map.sazumi_cells) return "The whole screen responds"
    val sazumi_columns = sazumi_map.sazumi_columns
    val sazumi_rows = sazumi_map.sazumi_rows
    val sazumi_all_columns = 0 until sazumi_columns
    val sazumi_all_rows = 0 until sazumi_rows
    val sazumi_top = brokenShare(sazumi_map, sazumi_all_columns, 0 until sazumi_rows / 2)
    val sazumi_bottom = brokenShare(sazumi_map, sazumi_all_columns, (sazumi_rows + 1) / 2 until sazumi_rows)
    val sazumi_left = brokenShare(sazumi_map, 0 until sazumi_columns / 2, sazumi_all_rows)
    val sazumi_right = brokenShare(sazumi_map, (sazumi_columns + 1) / 2 until sazumi_columns, sazumi_all_rows)
    return when {
        sazumi_top >= 0.7f && sazumi_bottom <= 0.2f -> "Top half not responding"
        sazumi_bottom >= 0.7f && sazumi_top <= 0.2f -> "Bottom half not responding"
        sazumi_left >= 0.7f && sazumi_right <= 0.2f -> "Left half not responding"
        sazumi_right >= 0.7f && sazumi_left <= 0.2f -> "Right half not responding"
        else -> "${(100 - sazumi_map.sazumi_percent).coerceAtLeast(1)}% not responding"
    }
}

fun buttonOnTop(sazumi_map: ScreenMap?): Boolean {
    if (sazumi_map == null || sazumi_map.sazumi_rows < 4) return false
    val sazumi_columns = 0 until sazumi_map.sazumi_columns
    val sazumi_top = brokenShare(sazumi_map, sazumi_columns, 0..1)
    val sazumi_bottom = brokenShare(sazumi_map, sazumi_columns, sazumi_map.sazumi_rows - 2 until sazumi_map.sazumi_rows)
    return sazumi_bottom > 0.5f && sazumi_top < sazumi_bottom
}

fun cursorGain(sazumi_speed: Float): Float {
    val sazumi_step = ((sazumi_speed - 0.08f) / 1.4f).coerceIn(0f, 1f)
    return 0.8f + 2.4f * sazumi_step * sazumi_step * (3f - 2f * sazumi_step)
}
