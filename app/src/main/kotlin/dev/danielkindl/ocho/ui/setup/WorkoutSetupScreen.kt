package dev.danielkindl.ocho.ui.setup

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.danielkindl.ocho.R
import dev.danielkindl.ocho.core.format.formatCountdown
import dev.danielkindl.ocho.domain.model.Phase
import dev.danielkindl.ocho.domain.model.SessionRequest
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset
import dev.danielkindl.ocho.domain.model.limitPresetName
import dev.danielkindl.ocho.domain.model.minutesSecondsToMillis
import dev.danielkindl.ocho.ui.components.DeletePresetDialog
import dev.danielkindl.ocho.ui.components.DurationPicker
import dev.danielkindl.ocho.ui.components.ErrorPlate
import dev.danielkindl.ocho.ui.components.SavePresetDialog
import dev.danielkindl.ocho.ui.components.StartButton
import dev.danielkindl.ocho.ui.text.nameText
import dev.danielkindl.ocho.ui.text.roundsText
import dev.danielkindl.ocho.ui.text.titleRes
import dev.danielkindl.ocho.ui.theme.phaseTheme

private const val SECONDS_PER_MINUTE = 60

/** From this width a window that is wider than high puts the plates beside the controls. */
private val SIDE_BY_SIDE_WIDTH = 560.dp
private val SIDE_CONTROLS_WIDTH = 320.dp
private val MAX_CONTROLS_WIDTH = 640.dp

/** What a plate needs below its label: the number, and the space around both. */
private val MIN_PLATE_BODY = 80.dp
private val PLATE_LABEL_HEIGHT = 32.dp

/**
 * What the user can change on the setup screen.
 *
 * @property onStep moves a duration by steps, up or down.
 * @property onSetSeconds sets a duration exactly.
 * @property onChangeRounds adds rounds or takes them away.
 * @property onStart starts the workout.
 */
internal class SetupActions(
    val onStep: (SetupField, Int) -> Unit,
    val onSetSeconds: (SetupField, Int) -> Unit,
    val onChangeRounds: (Int) -> Unit,
    val onStart: () -> Unit,
)

/**
 * Sets up a workout of any mode, on the plates it will run on.
 *
 * The mode arrives as a navigation argument and selects the plates. There are no fields:
 * the screen is the timer, stopped, with every number in reach.
 *
 * @param onStartSession receives the assembled request; navigation is the caller's
 *   concern, so this screen stays independent of the nav graph.
 */
@Composable
fun WorkoutSetupScreen(
    onStartSession: (SessionRequest) -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: WorkoutSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preset by viewModel.openedPreset.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { SetupTopBar(state, preset, viewModel, onNavigateUp) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        SetupContent(
            state = state,
            actions = SetupActions(
                onStep = viewModel::step,
                onSetSeconds = viewModel::setSeconds,
                onChangeRounds = viewModel::changeRounds,
                onStart = {
                    viewModel.rememberStart()
                    onStartSession(state.toRequest())
                },
            ),
            modifier = Modifier.padding(padding),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupTopBar(
    state: WorkoutSetupUiState,
    preset: WorkoutPreset?,
    viewModel: WorkoutSetupViewModel,
    onNavigateUp: () -> Unit,
) {
    TopAppBar(
        title = { Text(preset?.name ?: stringResource(state.mode.titleRes()), maxLines = 1) },
        navigationIcon = {
            IconButton(onClick = onNavigateUp) {
                Icon(
                    painterResource(R.drawable.ic_arrow_left),
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        },
        actions = {
            if (preset != null && !preset.builtIn) {
                DeleteAction(preset.name) {
                    viewModel.deletePreset()
                    onNavigateUp()
                }
            }
            SaveAction(state, preset, viewModel)
        },
    )
}

@Composable
private fun DeleteAction(presetName: String, onDelete: () -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    if (asking) {
        DeletePresetDialog(
            presetName = presetName,
            onConfirm = {
                asking = false
                onDelete()
            },
            onDismiss = { asking = false },
        )
    }
    IconButton(onClick = { asking = true }) {
        Icon(
            painterResource(R.drawable.ic_trash),
            contentDescription = stringResource(R.string.preset_delete_accessibility, presetName),
        )
    }
}

@Composable
private fun SaveAction(
    state: WorkoutSetupUiState,
    preset: WorkoutPreset?,
    viewModel: WorkoutSetupViewModel,
) {
    val generatedName = state.nameText()
    var asking by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }

    if (asking) {
        SavePresetDialog(
            name = name,
            onNameChange = { name = it },
            onSave = {
                asking = false
                viewModel.savePreset(name = name.limitPresetName(), fallbackName = generatedName)
            },
            onDismiss = { asking = false },
        )
    }
    IconButton(
        enabled = state.isValid,
        onClick = {
            name = preset?.name ?: generatedName
            asking = true
        },
    ) {
        Icon(
            painterResource(R.drawable.ic_bookmark_plus),
            contentDescription = stringResource(R.string.preset_save_accessibility),
        )
    }
}

/** The plates and the controls below or beside them. Internal so that it can be tested. */
@Composable
internal fun SetupContent(
    state: WorkoutSetupUiState,
    actions: SetupActions,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= SIDE_BY_SIDE_WIDTH && maxWidth > maxHeight) {
            Row {
                Plates(
                    state,
                    actions,
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom),
                    Modifier.weight(1f).fillMaxHeight(),
                )
                SetupControls(
                    state,
                    actions,
                    Modifier
                        .align(Alignment.CenterVertically)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom),
                        )
                        .widthIn(max = SIDE_CONTROLS_WIDTH)
                        .verticalScroll(rememberScrollState()),
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Plates(
                    state,
                    actions,
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    Modifier.weight(1f).fillMaxWidth(),
                )
                SetupControls(
                    state,
                    actions,
                    Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        )
                        .widthIn(max = MAX_CONTROLS_WIDTH),
                )
            }
        }
    }
}

/** The plates share the height. Where it is too little for them all, they scroll. */
@Composable
private fun Plates(
    state: WorkoutSetupUiState,
    actions: SetupActions,
    insets: WindowInsets,
    modifier: Modifier,
) {
    val dark = isSystemInDarkTheme()
    var editing by rememberSaveable { mutableStateOf<SetupField?>(null) }

    editing?.let { field ->
        ExactTimeDialog(
            label = stringResource(field.labelRes(state.mode)),
            seconds = state.secondsOf(field),
            onSet = { seconds ->
                editing = null
                actions.onSetSeconds(field, seconds)
            },
            onDismiss = { editing = null },
        )
    }
    BoxWithConstraints(modifier) {
        // The last plate runs under the bar at the bottom, so it is higher by as much.
        val bottom = insets.asPaddingValues().calculateBottomPadding()
        val shared = (maxHeight - bottom) / state.fields.size
        val least = MIN_PLATE_BODY + PLATE_LABEL_HEIGHT * LocalDensity.current.fontScale
        Column(Modifier.verticalScroll(rememberScrollState())) {
            state.fields.forEach { field ->
                val last = field == state.fields.last()
                val phase = if (field == SetupField.REST) Phase.REST else Phase.WORK
                DurationPlate(
                    label = stringResource(field.labelRes(state.mode)),
                    value = minutesSecondsToMillis(0, state.secondsOf(field)).formatCountdown(),
                    theme = phaseTheme(phase, dark),
                    onStep = { steps -> actions.onStep(field, steps) },
                    onEdit = { editing = field },
                    insets = if (last) insets else insets.only(WindowInsetsSides.Horizontal),
                    modifier = Modifier.fillMaxWidth().height(maxOf(shared, least) + if (last) bottom else 0.dp),
                )
            }
        }
    }
}

private fun SetupField.labelRes(mode: WorkoutMode): Int = when {
    this == SetupField.REST -> R.string.setup_rest
    mode == WorkoutMode.EMOM -> R.string.setup_every
    else -> R.string.setup_work
}

@Composable
private fun SetupControls(
    state: WorkoutSetupUiState,
    actions: SetupActions,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.intervalExceedsTotal) {
            ErrorPlate(message = stringResource(R.string.setup_interval_error))
        }
        if (state.mode != WorkoutMode.AMRAP) {
            RoundsStepper(state, actions.onChangeRounds)
        }
        StartButton(onClick = actions.onStart, enabled = state.isValid)
    }
}

@Composable
private fun RoundsStepper(state: WorkoutSetupUiState, onChange: (Int) -> Unit) {
    val sets = state.mode == WorkoutMode.CUSTOM
    val container = MaterialTheme.colorScheme.surfaceVariant
    val content = MaterialTheme.colorScheme.onSurface
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepButton(
            icon = R.drawable.ic_minus,
            description = stringResource(if (sets) R.string.setup_fewer_sets else R.string.setup_fewer_rounds),
            container = container,
            content = content,
            onClick = { onChange(-1) },
        )
        DragToStep(onChange, Modifier.weight(1f)) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    state.roundsText(),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.setup_total_time, state.runningMillis.formatCountdown()),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        StepButton(
            icon = R.drawable.ic_plus,
            description = stringResource(if (sets) R.string.setup_more_sets else R.string.setup_more_rounds),
            container = container,
            content = content,
            onClick = { onChange(1) },
        )
    }
}

@Composable
private fun ExactTimeDialog(
    label: String,
    seconds: Int,
    onSet: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var minutesPart by rememberSaveable { mutableIntStateOf(seconds / SECONDS_PER_MINUTE) }
    var secondsPart by rememberSaveable { mutableIntStateOf(seconds % SECONDS_PER_MINUTE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            DurationPicker(
                label = label,
                minutes = minutesPart,
                seconds = secondsPart,
                onMinutesChange = { minutesPart = it },
                onSecondsChange = { secondsPart = it },
                containerColor = AlertDialogDefaults.containerColor,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSet(minutesPart * SECONDS_PER_MINUTE + secondsPart) }) {
                Text(stringResource(R.string.setup_set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
