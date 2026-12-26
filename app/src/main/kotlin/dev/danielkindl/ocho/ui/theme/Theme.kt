package dev.danielkindl.ocho.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/*
 * Every surface role is set. One left out falls back to a purple-grey Material default,
 * which is what cards and dialogs then show.
 */

internal val DarkColors = darkColorScheme(
    primary = Green400,
    onPrimary = N950,
    primaryContainer = Green800,
    onPrimaryContainer = Green100,
    secondary = N300,
    background = N950,
    onBackground = N50,
    surface = N900,
    onSurface = N50,
    surfaceVariant = N800,
    onSurfaceVariant = N300,
    error = Red500,
    onError = N0,
    outline = N700,
    outlineVariant = N700,
    surfaceTint = Green400,
    surfaceDim = N950,
    surfaceBright = N700,
    surfaceContainerLowest = N950,
    surfaceContainerLow = N900,
    surfaceContainer = N900,
    surfaceContainerHigh = N800,
    surfaceContainerHighest = N800,
)

internal val LightColors = lightColorScheme(
    primary = Green500,
    onPrimary = N0,
    primaryContainer = Green100,
    onPrimaryContainer = Green900,
    secondary = N600,
    background = N50,
    onBackground = N900,
    surface = N0,
    onSurface = N900,
    surfaceVariant = N100,
    onSurfaceVariant = N600,
    error = Red500,
    onError = N0,
    outline = N300,
    outlineVariant = N200,
    surfaceTint = Green500,
    surfaceDim = N200,
    surfaceBright = N0,
    surfaceContainerLowest = N0,
    surfaceContainerLow = N50,
    surfaceContainer = N100,
    surfaceContainerHigh = N100,
    surfaceContainerHighest = N100,
)

/**
 * Applies the Ocho colour scheme and typography.
 *
 * Deliberately ignores Material You dynamic colour: the phase backgrounds carry
 * meaning — red is work, green is rest — and letting the system recolour them would
 * destroy the signal the user reads mid-workout.
 */
@Composable
fun OchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // Only the icon polarity is set here. Tinting the bar itself is
            // deprecated and unnecessary: MainActivity draws edge to edge, so the
            // bar takes the colour of whatever is painted behind it.
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OchoTypography,
        content = content,
    )
}
