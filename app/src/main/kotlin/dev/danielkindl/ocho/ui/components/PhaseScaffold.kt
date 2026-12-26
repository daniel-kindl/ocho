package dev.danielkindl.ocho.ui.components

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.view.WindowCompat
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.ui.theme.PhaseTheme
import dev.danielkindl.ocho.ui.theme.phaseTheme
import dev.danielkindl.ocho.ui.theme.readableOn
import kotlin.math.min

/** Duration of the phase colour crossfade. */
private const val PHASE_CROSSFADE_MILLIS = 340

/** `ease-in-out` from the design system, used for movement and the phase crossfade. */
private val PhaseEasing = CubicBezierEasing(0.62f, 0.02f, 0.28f, 1f)

/** The clock never gets smaller than this, on any window. */
private val MIN_CLOCK_SIZE = 48.dp

/** The narrowest text the clock is sized for, so that `9:59` is as large as `10:00`. */
private const val CLOCK_TEMPLATE = "00:00"

/** Below this height the session is short of vertical space. */
private val SHORT_WINDOW = 480.dp

/** A short window needs this width for the readout and the controls side by side. */
private val SIDE_BY_SIDE_WIDTH = 560.dp

/**
 * True when the user has turned system animations off.
 *
 * Read once per composition rather than observed: the setting cannot change while a
 * workout is on screen, and polling it every frame would cost more than it saves.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val contentResolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Full-bleed phase background shared by both session screens.
 *
 * Crossfades the plate over 340ms when [phase] changes, and tints the system bars to
 * match so the colour runs edge to edge. Motion here is decoration; the colour is
 * the information. Audio and haptic cues fire on the frame the interval flips and
 * are never gated on this animation — with animations off the swap is instant and
 * the cue is unaffected.
 *
 * @param content receives the resolved [PhaseTheme] so children can colour text
 *   against the current plate.
 */
@Composable
fun PhaseScaffold(
    phase: Phase,
    content: @Composable (PhaseTheme) -> Unit,
) {
    val target = phaseTheme(phase, isSystemInDarkTheme())
    val reducedMotion = rememberReducedMotionEnabled()

    val plate by animateColorAsState(
        targetValue = target.plate,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = PHASE_CROSSFADE_MILLIS, easing = PhaseEasing)
        },
        label = "phase-plate",
    )

    KeepSystemBarIcons()

    // The plate runs behind the status and navigation bars, so their icons have to
    // follow the plate's polarity rather than the app theme's.
    val view = LocalView.current
    if (!view.isInEditMode) {
        val lightIcons = target.onPlate.luminance() < HALF
        SideEffect {
            // The plate is drawn edge to edge behind the bars, so only the icon
            // polarity needs setting. Tinting the bar is deprecated and would fight
            // the plate anyway.
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightIcons
                isAppearanceLightNavigationBars = lightIcons
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(plate),
        contentAlignment = Alignment.Center,
    ) {
        content(PhaseTheme(plate = plate, onPlate = readableOn(plate)))
    }
}

/**
 * Gives the system bars back as they were when the session leaves the screen.
 *
 * Nothing else would: the app theme sets them only when it recomposes, and navigating
 * back does not recompose it. In light theme the next screen then had white icons on
 * a white bar.
 */
@Composable
private fun KeepSystemBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        val lightStatusBars = controller.isAppearanceLightStatusBars
        val lightNavigationBars = controller.isAppearanceLightNavigationBars
        onDispose {
            controller.isAppearanceLightStatusBars = lightStatusBars
            controller.isAppearanceLightNavigationBars = lightNavigationBars
        }
    }
}

/** Midpoint of the 0..1 luminance range, used to pick system-bar icon polarity. */
private const val HALF = 0.5f

/**
 * The uppercase line naming the current phase.
 *
 * This is the redundant, non-colour carrier of the same information the plate
 * conveys, and it is why the phase system stays legible with no colour vision at
 * all. It is never omitted, even when the colour seems unambiguous.
 */
@Composable
fun PhaseLabel(text: String, onPlate: Color, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleMedium,
        letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
        color = onPlate,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/**
 * The dominant clock numeral, in `MM:SS`, as large as its space allows.
 *
 * Weighted in the readout, so that the lines around it are measured first and large
 * text never pushes them out of the window.
 *
 * Takes `displayLarge`, which carries tabular figures so the digits do not shift
 * width as they count down. The size comes from the number of characters rather than
 * from the digits, so it does not change from one second to the next. It ignores the
 * system font scale, because it already fills the window.
 */
@Composable
fun ColumnScope.PhaseClock(text: String, onPlate: Color) {
    FittedClock(
        text = text,
        template = CLOCK_TEMPLATE.padStart(text.length, '0'),
        color = onPlate,
        modifier = Modifier.weight(1f, fill = false),
    )
}

/**
 * A clock numeral as large as [modifier] leaves room for.
 *
 * @param template the text it is sized for, so that it need not resize with each digit.
 */
@Composable
fun FittedClock(text: String, template: String, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val reference = MaterialTheme.typography.displayLarge.copy(lineHeight = 1.em)

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val clockSize = remember(constraints, template, density, reference) {
            val measured = measurer.measure(template, reference, softWrap = false).size
            val scale = min(
                constraints.maxWidth.toFloat() / measured.width,
                constraints.maxHeight.toFloat() / measured.height,
            )
            with(density) {
                (reference.fontSize.toPx() * scale).coerceAtLeast(MIN_CLOCK_SIZE.toPx()).toSp()
            }
        }
        Text(
            text = text,
            style = reference.copy(fontSize = clockSize),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * The arrangement every session state shares: the phase label, the readout and the
 * controls.
 *
 * Stacked in a tall window. In a short and wide one, such as a phone in landscape, the
 * controls move beside the readout. Stacked there, they would be squeezed below their
 * touch targets.
 *
 * @param label names the phase.
 * @param progress how far the workout is, if it has started. Below the label, or above
 *   the controls when they are side by side: there is room there, and the clock needs it.
 * @param readout the clock and the lines below it, centred in the space that is left.
 *   Its argument is false when the window or the text size leaves room for the essential lines only.
 * @param controls the buttons, at their full height in either arrangement.
 */
@Composable
fun SessionLayout(
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    progress: @Composable () -> Unit = {},
    controls: @Composable ColumnScope.() -> Unit,
    readout: @Composable ColumnScope.(hasRoom: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        val short = maxHeight < SHORT_WINDOW
        // Large text takes the height that a short window does not have.
        val hasRoom = maxHeight >= SHORT_WINDOW * LocalDensity.current.fontScale.coerceAtLeast(1f)
        if (short && maxWidth >= SIDE_BY_SIDE_WIDTH) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LabelledReadout(label, { readout(true) }, Modifier.weight(1f).fillMaxHeight())
                Controls(
                    {
                        progress()
                        controls()
                    },
                    Modifier.weight(1f),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = if (short) 16.dp else 32.dp),
            ) {
                LabelledReadout(
                    label = {
                        label()
                        progress()
                    },
                    readout = { readout(hasRoom) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                Controls(controls, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LabelledReadout(
    label: @Composable () -> Unit,
    readout: @Composable ColumnScope.() -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        label()
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = readout,
        )
    }
}

@Composable
private fun Controls(controls: @Composable ColumnScope.() -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = controls,
    )
}
