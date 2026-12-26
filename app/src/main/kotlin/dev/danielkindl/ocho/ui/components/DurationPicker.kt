package dev.danielkindl.ocho.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.danielkindl.ocho.R

/**
 * MM:SS duration picker using a drum-roll scroll wheel.
 * Minutes: 0–99, Seconds: 0–59. Both wrap around.
 *
 * @param containerColor the surface behind it, which the wheels fade into.
 */
@Composable
fun DurationPicker(
    label: String,
    minutes: Int,
    seconds: Int,
    onMinutesChange: (Int) -> Unit,
    onSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.background,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WheelPicker(
                    count = 100,
                    selected = minutes,
                    onSelect = onMinutesChange,
                    itemHeight = 44.dp,
                    pickerWidth = 80.dp,
                    containerColor = containerColor,
                    contentDescription = stringResource(R.string.duration_picker_minutes, label),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.duration_minutes_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = ":",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WheelPicker(
                    count = 60,
                    selected = seconds,
                    onSelect = onSecondsChange,
                    itemHeight = 44.dp,
                    pickerWidth = 80.dp,
                    containerColor = containerColor,
                    contentDescription = stringResource(R.string.duration_picker_seconds, label),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.duration_seconds_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
