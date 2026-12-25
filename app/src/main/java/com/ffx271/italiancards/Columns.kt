package com.ffx271.italiancards

/**
 * Shares [available] width between table columns in proportion to [weights], but never gives a column
 * less than its [minimums] entry (the width of its longest word). Columns that hit their minimum keep it,
 * and the rest of the space is shared again among the others. If even the minimums don't fit, the
 * minimums are used and the table is as wide as it needs to be.
 */
fun columnWidths(available: Float, weights: List<Float>, minimums: List<Float>): List<Float> {
    val fixed = BooleanArray(weights.size)
    var widths = List(weights.size) { 0f }
    while (true) {
        val left = available - weights.indices.filter { fixed[it] }.sumOf { minimums[it].toDouble() }.toFloat()
        val share = weights.indices.filter { !fixed[it] }.sumOf { weights[it].toDouble() }.toFloat()
        widths = weights.indices.map { if (fixed[it]) minimums[it] else left * weights[it] / share }
        val tooNarrow = weights.indices.filter { !fixed[it] && widths[it] < minimums[it] }
        if (tooNarrow.isEmpty()) return widths
        tooNarrow.forEach { fixed[it] = true }
        if (fixed.all { it }) return minimums
    }
}
