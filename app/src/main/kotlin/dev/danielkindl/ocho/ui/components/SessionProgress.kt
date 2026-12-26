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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatElapsed
import dev.danielkindl.ocho.domain.model.WorkoutPlan
import dev.danielkindl.ocho.domain.model.pieces
import dev.danielkindl.ocho.domain.model.runningMillis

private val STRIP_HEIGHT = 16.dp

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
            forEachPiece(pieces) { piece, start, left, width ->
                val done = (elapsedMillis - start).toFloat() / piece.durationMillis
                drawRect(onPlate.copy(alpha = AHEAD_ALPHA), Offset(left, 0f), Size(width, size.height))
                drawRect(onPlate, Offset(left, 0f), Size(width * done.coerceIn(0f, 1f), size.height))
            }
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
