package com.drawingwall

/** Page layout. Must match drawing-wall/templates.py exactly, or old printed sheets stop working. */
object Sheets {
    /** Order sets the marker ids: kind index * 4 + corner. Only ever add to the END. */
    val KINDS = listOf("bunny", "penguin", "dino", "bird", "fish")

    const val PAGE_W = 1700
    const val PAGE_H = 2200
    const val MARK = 170
    const val MARGIN = 90
    val ART = intArrayOf(150, 330, 1400, 1320)     // x, y, w, h
    val NAME = intArrayOf(350, 1790, 1000, 220)

    /** Top-left of a marker. Corners: 0=TL 1=TR 2=BR 3=BL */
    fun markerOrigin(corner: Int): Pair<Int, Int> {
        val r = PAGE_W - MARGIN - MARK
        val b = PAGE_H - MARGIN - MARK
        return when (corner) {
            0 -> MARGIN to MARGIN
            1 -> r to MARGIN
            2 -> r to b
            else -> MARGIN to b
        }
    }
}
