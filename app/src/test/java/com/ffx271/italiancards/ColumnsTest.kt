package com.ffx271.italiancards

import org.junit.Assert.assertEquals
import org.junit.Test

class ColumnsTest {
    private fun assertWidths(expected: List<Float>, actual: List<Float>) =
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01f) }

    @Test fun sharesByWeightWhenEverythingFits() =
        assertWidths(listOf(100f, 200f), columnWidths(300f, listOf(1f, 2f), listOf(50f, 50f)))

    @Test fun aLongWordGetsItsWidthFromTheOthers() =
        // The last column needs 120 for its longest word; the other two share what's left by weight.
        assertWidths(listOf(80f, 100f, 120f), columnWidths(300f, listOf(12f, 15f, 16f), listOf(60f, 70f, 120f)))

    @Test fun minimumsWinWhenNothingFits() =
        assertWidths(listOf(100f, 150f), columnWidths(200f, listOf(1f, 1f), listOf(100f, 150f)))
}
