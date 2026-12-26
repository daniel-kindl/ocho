package dev.danielkindl.ocho.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatElapsed
import dev.danielkindl.ocho.domain.model.PlanPiece
import dev.danielkindl.ocho.domain.model.WorkoutPlan
import dev.danielkindl.ocho.domain.model.pieces
import dev.danielkindl.ocho.domain.model.runningMillis

private val STRIP_HEIGHT = 16.dp
private val STRIP_GAP = 2.dp

/** A piece narrower than this many gaps is drawn without a gap, or it would vanish. */
private const val MIN_PIECE_GAPS = 2

/** Opacity of the part still to come. A shape, not text, so 4.5:1 does not apply to it. */
private const val AHEAD_ALPHA = 0.32f

/**
 * How far the workout is: a strip with every phase in it, the time done and the time left.
 *
 * Drawn in the on-plate colour alone. The phase colours are the plate itself here, and a
 * work piece on the work plate would not show.
 */
@Composable
fun SessionProgress(
    plan: WorkoutPlan,
    elapsedMillis: Long,
    onPlate: Color,
    modifier: Modifier = Modifier,
) {
    val pieces = remember(plan) { plan.pieces() }
    val total = remember(plan) { plan.runningMillis }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(STRIP_HEIGHT)) {
            drawPieces(pieces, total, elapsedMillis, onPlate)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(elapsedMillis.formatElapsed(), color = onPlate, style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(
                    R.string.session_time_left,
                    (total - elapsedMillis).coerceAtLeast(0L).formatElapsed(),
                ),
                color = onPlate,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

private fun DrawScope.drawPieces(pieces: List<PlanPiece>, total: Long, elapsed: Long, color: Color) {
    if (total <= 0L) return
    val perMilli = size.width / total
    var start = 0L
    pieces.forEach { piece ->
        val left = start * perMilli
        val full = piece.durationMillis * perMilli
        val gap = STRIP_GAP.toPx().takeIf { full > it * MIN_PIECE_GAPS } ?: 0f
        val done = ((elapsed - start) * perMilli).coerceIn(0f, full - gap)
        drawRect(color.copy(alpha = AHEAD_ALPHA), Offset(left, 0f), Size(full - gap, size.height))
        drawRect(color, Offset(left, 0f), Size(done, size.height))
        start += piece.durationMillis
    }
}
