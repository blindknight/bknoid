package com.bknoid.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.bknoid.app.ui.theme.CobaltBlue
import com.bknoid.app.ui.theme.ElectricBlue
import com.bknoid.app.ui.theme.IceBlue
import com.bknoid.app.ui.theme.Silver
import com.bknoid.app.ui.theme.SilverLight
import com.bknoid.app.ui.theme.SilverSteel

/**
 * Axis-aligned rectangular block on the playfield. Coordinates are in
 * playfield pixels; [row] only selects the face colour.
 */
internal data class GameBlock(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val row: Int = 0,
)

internal const val DefaultBlockColumns = 5
internal const val DefaultBlockRows = 3

/**
 * Builds the default grid of rectangular blocks in the upper part of the
 * playfield. Blocks are static obstacles for now: the ball reflects off them,
 * but they are not destroyed yet.
 */
internal fun defaultBlocks(fieldWidth: Float, fieldHeight: Float): List<GameBlock> {
    if (fieldWidth <= 0f || fieldHeight <= 0f) return emptyList()

    val sideMargin = fieldWidth * 0.08f
    val topMargin = fieldHeight * 0.10f
    val horizontalGap = fieldWidth * 0.025f
    val verticalGap = fieldHeight * 0.018f
    val blockWidth =
        (fieldWidth - sideMargin * 2f - horizontalGap * (DefaultBlockColumns - 1)) /
            DefaultBlockColumns
    val blockHeight = fieldHeight * 0.038f
    if (blockWidth <= 0f || blockHeight <= 0f) return emptyList()

    return buildList {
        for (row in 0 until DefaultBlockRows) {
            for (column in 0 until DefaultBlockColumns) {
                val left = sideMargin + column * (blockWidth + horizontalGap)
                val top = topMargin + row * (blockHeight + verticalGap)
                add(
                    GameBlock(
                        left = left,
                        top = top,
                        right = left + blockWidth,
                        bottom = top + blockHeight,
                        row = row,
                    ),
                )
            }
        }
    }
}

/** Draws [blocks] in the coordinate space of the playfield. */
@Composable
internal fun BKNoidBlocks(
    blocks: List<GameBlock>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        blocks.forEach { block -> drawBlock(block) }
    }
}

private fun DrawScope.drawBlock(block: GameBlock) {
    val topLeft = Offset(block.left, block.top)
    val blockSize = Size(block.right - block.left, block.bottom - block.top)
    val colors = when (block.row % 3) {
        0 -> listOf(IceBlue, ElectricBlue, CobaltBlue)
        1 -> listOf(SilverLight, Silver, SilverSteel)
        else -> listOf(ElectricBlue, CobaltBlue, Color(0xFF123A82))
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = colors,
            startY = block.top,
            endY = block.bottom,
        ),
        topLeft = topLeft,
        size = blockSize,
    )

    val borderWidth = 1.dp.toPx()
    drawRect(
        color = SilverLight.copy(alpha = 0.65f),
        topLeft = topLeft,
        size = blockSize,
        style = Stroke(width = borderWidth),
    )
    // Thin highlight along the top edge so the blocks read as metal plates.
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(block.left + borderWidth, block.top + borderWidth),
        end = Offset(block.right - borderWidth, block.top + borderWidth),
        strokeWidth = borderWidth,
    )
}
