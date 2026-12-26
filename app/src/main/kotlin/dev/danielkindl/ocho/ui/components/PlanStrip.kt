package dev.danielkindl.ocho.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.domain.model.PlanPiece
import dev.danielkindl.ocho.domain.model.WorkoutPlan
import dev.danielkindl.ocho.domain.model.pieces
import dev.danielkindl.ocho.ui.theme.phaseTheme

private val PREVIEW_HEIGHT = 12.dp
private val PREVIEW_CORNER = 3.dp
private val STRIP_GAP = 2.dp

/** A piece narrower than this many gaps is drawn without a gap, or it would vanish. */
private const val MIN_PIECE_GAPS = 2

/**
 * The shape of a workout before it starts, every round in proportion.
 *
 * In the colours of the session screen, so it shows what the workout will look like.
 */
@Composable
fun PlanStrip(plan: WorkoutPlan, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val pieces = remember(plan) { plan.pieces() }

    Canvas(modifier = modifier.fillMaxWidth().height(PREVIEW_HEIGHT)) {
        forEachPiece(pieces) { piece, _, left, width ->
            val corner = PREVIEW_CORNER.toPx().coerceAtMost(width / 2)
            drawRoundRect(
                color = phaseTheme(piece.phase, dark).plate,
                topLeft = Offset(left, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(corner),
            )
        }
    }
}

/**
 * Places [pieces] side by side over the full width, each as wide as it is long.
 *
 * @param draw receives a piece, the millis before it, its left edge and its width.
 */
internal fun DrawScope.forEachPiece(
    pieces: List<PlanPiece>,
    draw: DrawScope.(piece: PlanPiece, startMillis: Long, left: Float, width: Float) -> Unit,
) {
    val total = pieces.sumOf { it.durationMillis }
    if (total <= 0L) return
    var start = 0L
    pieces.forEachIndexed { index, piece ->
        val full = size.width * piece.durationMillis / total
        val gap = STRIP_GAP.toPx().takeIf { index < pieces.lastIndex && full > it * MIN_PIECE_GAPS } ?: 0f
        draw(piece, start, size.width * start / total, full - gap)
        start += piece.durationMillis
    }
}
