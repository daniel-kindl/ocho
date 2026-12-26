package dev.danielkindl.ocho.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.ui.components.FittedClock
import dev.danielkindl.ocho.ui.components.PhaseLabel
import dev.danielkindl.ocho.ui.theme.PhaseTheme

/** How far a finger moves for one step. */
private val DRAG_STEP = 12.dp

/** Size of the round buttons next to a value. */
private val STEP_BUTTON_SIZE = 56.dp

/**
 * One duration of the workout, set on the colour it will have in the session.
 *
 * The buttons and a vertical drag on the number move it in steps. A tap on the number
 * asks for the exact time.
 *
 * @param value the duration as the session clock will show it.
 * @param insets what the colour runs under and the content stays clear of.
 */
@Composable
internal fun DurationPlate(
    label: String,
    value: String,
    theme: PhaseTheme,
    onStep: (Int) -> Unit,
    onEdit: () -> Unit,
    insets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.setup_value, label, value)
    Column(
        modifier = modifier
            .background(theme.plate)
            .windowInsetsPadding(insets)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PhaseLabel(label, theme.onPlate)
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepButton(
                icon = R.drawable.ic_minus,
                description = stringResource(R.string.setup_less, label),
                container = theme.controlFill,
                content = theme.onControl,
                onClick = { onStep(-1) },
            )
            DragToStep(onStep, Modifier.weight(1f)) {
                FittedClock(
                    text = value,
                    template = value.map { if (it.isDigit()) '0' else it }.joinToString(""),
                    color = theme.onPlate,
                    modifier = Modifier
                        .clickable(
                            onClickLabel = stringResource(R.string.setup_edit),
                            role = Role.Button,
                            onClick = onEdit,
                        )
                        .semantics {
                            contentDescription = description
                            liveRegion = LiveRegionMode.Polite
                        },
                )
            }
            StepButton(
                icon = R.drawable.ic_plus,
                description = stringResource(R.string.setup_more, label),
                container = theme.controlFill,
                content = theme.onControl,
                onClick = { onStep(1) },
            )
        }
    }
}

/** Turns a vertical drag over [content] into steps, up for more. */
@Composable
internal fun DragToStep(
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val step = with(LocalDensity.current) { DRAG_STEP.toPx() }
    var travelled by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta ->
        travelled -= delta
        val steps = (travelled / step).toInt()
        if (steps != 0) {
            travelled -= steps * step
            onStep(steps)
        }
    }
    Box(
        modifier = modifier.draggable(
            state = drag,
            orientation = Orientation.Vertical,
            onDragStarted = { travelled = 0f },
        ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** A round button that makes a value smaller or larger. */
@Composable
internal fun StepButton(
    icon: Int,
    description: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = content,
        ),
        modifier = Modifier.size(STEP_BUTTON_SIZE),
    ) {
        Icon(painterResource(icon), contentDescription = description, modifier = Modifier.size(24.dp))
    }
}
