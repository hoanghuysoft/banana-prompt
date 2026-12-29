package com.techfox.bananaprompt.ui.utils

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/**
 * Adaptive [GridCells] that keeps at least [minColumns] columns on compact screens
 * while adding columns automatically on wide/tablet screens so cards stay well-proportioned.
 */
data class AdaptiveGridCells(
    private val minCellWidth: Dp,
    private val minColumns: Int = 2
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int
    ): List<Int> {
        val minSizePx = minCellWidth.roundToPx().coerceAtLeast(1)
        val count = maxOf(
            minColumns,
            (availableSize + spacing) / (minSizePx + spacing)
        )
        val gridSizeWithoutSpacing = (availableSize - spacing * (count - 1)).coerceAtLeast(0)
        val slotSize = gridSizeWithoutSpacing / count
        val remainingPixels = gridSizeWithoutSpacing % count
        return List(count) { index ->
            slotSize + if (index < remainingPixels) 1 else 0
        }
    }
}
