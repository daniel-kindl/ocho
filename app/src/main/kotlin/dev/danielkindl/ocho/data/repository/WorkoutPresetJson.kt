package dev.danielkindl.ocho.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.danielkindl.ocho.domain.model.WorkoutMode
import dev.danielkindl.ocho.domain.model.WorkoutPreset

/**
 * A stored list of workouts under [key].
 *
 * A workout whose stored mode is unrecognised is dropped rather than defaulted. A
 * default would show it as a workout it is not, which is more confusing than it simply
 * not being there.
 */
internal fun workoutPresetStore(
    dataStore: DataStore<Preferences>,
    key: String,
): JsonListDataStore<WorkoutPreset> = JsonListDataStore(
    dataStore = dataStore,
    key = key,
    parseItem = { obj ->
        WorkoutPreset(
            id = obj.getString("id"),
            name = obj.getString("name"),
            mode = WorkoutMode.valueOf(obj.getString("mode")),
            totalMinutes = obj.getInt("totalMinutes"),
            totalSeconds = obj.getInt("totalSeconds"),
            setCount = obj.optInt("setCount"),
            intervalMinutes = obj.optInt("intervalMinutes"),
            intervalSeconds = obj.optInt("intervalSeconds"),
            workMinutes = obj.optInt("workMinutes"),
            workSeconds = obj.optInt("workSeconds"),
            restMinutes = obj.optInt("restMinutes"),
            restSeconds = obj.optInt("restSeconds"),
        )
    },
    serializeItem = { preset, obj ->
        obj.put("id", preset.id)
        obj.put("name", preset.name)
        obj.put("mode", preset.mode.name)
        obj.put("totalMinutes", preset.totalMinutes)
        obj.put("totalSeconds", preset.totalSeconds)
        obj.put("setCount", preset.setCount)
        obj.put("intervalMinutes", preset.intervalMinutes)
        obj.put("intervalSeconds", preset.intervalSeconds)
        obj.put("workMinutes", preset.workMinutes)
        obj.put("workSeconds", preset.workSeconds)
        obj.put("restMinutes", preset.restMinutes)
        obj.put("restSeconds", preset.restSeconds)
    },
    idOf = { it.id },
)
