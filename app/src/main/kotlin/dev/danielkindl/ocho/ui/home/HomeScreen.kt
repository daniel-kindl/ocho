package dev.danielkindl.ocho.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.model.toPlan
import dev.danielkindl.ocho.ui.components.PlanStrip
import dev.danielkindl.ocho.ui.components.StartButton
import dev.danielkindl.ocho.ui.setup.toSetupState
import dev.danielkindl.ocho.ui.text.lengthText
import dev.danielkindl.ocho.ui.text.nameText
import dev.danielkindl.ocho.ui.text.shortTitleRes
import dev.danielkindl.ocho.ui.text.summaryText
import dev.danielkindl.ocho.ui.text.titleRes

private val MAX_CONTENT_WIDTH = 640.dp
private val ROW_HEIGHT = 64.dp
private val CardShape = RoundedCornerShape(12.dp)

/** Eight rounds of 20 seconds of work and 10 of rest, which the app is named after. */
private val CLASSIC = WorkoutPreset(
    id = "classic",
    name = "",
    mode = WorkoutMode.TABATA,
    totalMinutes = 4,
    totalSeconds = 0,
    workSeconds = 20,
    restSeconds = 10,
)

/**
 * Where the user can go from Home.
 *
 * @property onStart starts a workout at once.
 * @property onOpenPreset opens a preset to look at or change it.
 * @property onOpenMode opens the setup of a mode, rather than one callback per mode, so
 *   adding a mode changes nothing in the navigation graph.
 * @property onOpenSettings opens the settings.
 */
internal class HomeActions(
    val onStart: (WorkoutPreset) -> Unit,
    val onOpenPreset: (WorkoutPreset) -> Unit,
    val onOpenMode: (WorkoutMode) -> Unit,
    val onOpenSettings: () -> Unit,
)

/**
 * Entry point: start the last workout or a preset at once, or set up a new timer.
 *
 * @param onStartSession receives the workout to run; navigation is the caller's concern.
 */
@Composable
fun HomeScreen(
    onStartSession: (SessionRequest) -> Unit,
    onOpenPreset: (WorkoutPreset) -> Unit,
    onOpenMode: (WorkoutMode) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        actions = HomeActions(
            onStart = { workout ->
                viewModel.rememberStart(workout)
                onStartSession(workout.toSetupState().toRequest())
            },
            onOpenPreset = onOpenPreset,
            onOpenMode = onOpenMode,
            onOpenSettings = onOpenSettings,
        ),
    )
}

/** Home for a given [state]. Internal so that it can be tested without a store. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(state: HomeUiState?, actions: HomeActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                // From resources, so a dev build titles itself "Ocho Dev" and it is
                // obvious at a glance which of the two installed apps is open.
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = actions.onOpenSettings) {
                        Icon(
                            painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.accessibility_settings),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state == null) return@Scaffold
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MAX_CONTENT_WIDTH)
                    .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
            ) {
                HomeSections(state, actions)
            }
        }
    }
}

@Composable
private fun HomeSections(state: HomeUiState, actions: HomeActions) {
    WorkoutCard(
        label = stringResource(
            if (state.last == null) R.string.home_try_classic else R.string.home_last_workout,
        ),
        workout = state.last ?: CLASSIC,
        onStart = actions.onStart,
    )
    if (state.presets.isNotEmpty()) {
        SectionTitle(stringResource(R.string.presets_title))
        state.presets.forEach { preset -> PresetRow(preset, actions) }
    }
    SectionTitle(stringResource(R.string.home_new_timer))
    if (state.last == null) {
        WorkoutMode.entries.forEach { mode -> ModeRow(mode, actions.onOpenMode) }
    } else {
        ModeGrid(actions.onOpenMode)
    }
}

@Composable
private fun WorkoutCard(label: String, workout: WorkoutPreset, onStart: (WorkoutPreset) -> Unit) {
    val state = workout.toSetupState()
    // A card is a surface with a 1dp hairline border and 12dp radius. The border does
    // the structural work.
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    workout.name.ifEmpty { state.nameText() },
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.isValid) PlanStrip(state.toRequest().toPlan())
            Text(
                state.lengthText(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StartButton(onClick = { onStart(workout) }, enabled = state.isValid)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(top = 24.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun PresetRow(preset: WorkoutPreset, actions: HomeActions) {
    val state = preset.toSetupState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RowText(
            title = preset.name,
            subtitle = state.summaryText(),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = ROW_HEIGHT)
                .clickable(role = Role.Button) { actions.onOpenPreset(preset) },
        )
        FilledIconButton(
            onClick = { actions.onStart(preset) },
            enabled = state.isValid,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_play),
                contentDescription = stringResource(R.string.home_start_accessibility, preset.name),
                modifier = Modifier.size(20.dp),
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ModeRow(mode: WorkoutMode, onOpenMode: (WorkoutMode) -> Unit) {
    RowText(
        title = stringResource(mode.titleRes()),
        subtitle = stringResource(mode.subtitleRes()),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(role = Role.Button) { onOpenMode(mode) },
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun RowText(title: String, subtitle: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModeGrid(onOpenMode: (WorkoutMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkoutMode.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { mode ->
                    OutlinedButton(
                        onClick = { onOpenMode(mode) },
                        shape = CardShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(mode.shortTitleRes()), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

private fun WorkoutMode.subtitleRes(): Int = when (this) {
    WorkoutMode.EMOM -> R.string.mode_emom_subtitle
    WorkoutMode.TABATA -> R.string.mode_tabata_subtitle
    WorkoutMode.AMRAP -> R.string.mode_amrap_subtitle
    WorkoutMode.CUSTOM -> R.string.mode_custom_subtitle
}
