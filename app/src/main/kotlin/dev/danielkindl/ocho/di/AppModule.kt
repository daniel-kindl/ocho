package dev.danielkindl.ocho.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dev.danielkindl.ocho.core.Clock
import dev.danielkindl.ocho.core.SystemClock
import dev.danielkindl.ocho.data.audio.AudioPlayer
import dev.danielkindl.ocho.data.audio.ToneAudioPlayer
import dev.danielkindl.ocho.data.repository.RecentWorkoutRepositoryImpl
import dev.danielkindl.ocho.data.repository.SettingsRepositoryImpl
import dev.danielkindl.ocho.data.repository.OnboardingRepositoryImpl
import dev.danielkindl.ocho.data.repository.WorkoutPresetRepositoryImpl
import dev.danielkindl.ocho.data.session.AndroidSessionServiceLauncher
import dev.danielkindl.ocho.data.session.SessionServiceLauncher
import dev.danielkindl.ocho.domain.engine.DefaultTabataEngineFactory
import dev.danielkindl.ocho.domain.engine.DefaultTimerEngineFactory
import dev.danielkindl.ocho.domain.engine.TabataEngineFactory
import dev.danielkindl.ocho.domain.engine.TimerEngineFactory
import dev.danielkindl.ocho.domain.engine.DefaultWorkoutEngineFactory
import dev.danielkindl.ocho.domain.engine.WorkoutEngineFactory
import dev.danielkindl.ocho.domain.model.BuiltInPresets
import dev.danielkindl.ocho.domain.model.DEVICE_CHECK_PRESETS
import dev.danielkindl.ocho.domain.repository.RecentWorkoutRepository
import dev.danielkindl.ocho.domain.repository.SettingsRepository
import dev.danielkindl.ocho.domain.repository.OnboardingRepository
import dev.danielkindl.ocho.domain.repository.WorkoutPresetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Application-wide bindings.
 *
 * The `@Binds` half maps each domain interface to its `data/` implementation, which
 * is what keeps `domain/` and `ui/` from ever naming an Android-facing class. The
 * `@Provides` half builds the things that have no injectable constructor.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    /** Binds the DataStore-backed settings store. */
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    /** Binds the DataStore-backed first-run setup state. */
    @Binds
    @Singleton
    abstract fun bindOnboardingRepository(impl: OnboardingRepositoryImpl): OnboardingRepository

    /** Binds the DataStore-backed preset store, shared by every mode. */
    @Binds
    @Singleton
    abstract fun bindWorkoutPresetRepository(
        impl: WorkoutPresetRepositoryImpl,
    ): WorkoutPresetRepository

    /** Binds the DataStore-backed memory of the last workouts. */
    @Binds
    @Singleton
    abstract fun bindRecentWorkoutRepository(
        impl: RecentWorkoutRepositoryImpl,
    ): RecentWorkoutRepository

    /** Binds the `ToneGenerator` player. Singleton because it owns a native audio handle. */
    @Binds
    @Singleton
    abstract fun bindAudioPlayer(impl: ToneAudioPlayer): AudioPlayer

    /** Binds the Android implementation that actually starts the foreground service. */
    @Binds
    @Singleton
    abstract fun bindSessionServiceLauncher(
        impl: AndroidSessionServiceLauncher,
    ): SessionServiceLauncher

    /** Bindings for types that have no injectable constructor. */
    companion object {

        /** The real system clock. Tests substitute a fake to make engine timing deterministic. */
        @Provides
        @Singleton
        fun provideClock(): Clock = SystemClock()

        /** Factory for EMOM engines; each session gets one scoped to its view model. */
        @Provides
        @Singleton
        fun provideTimerEngineFactory(clock: Clock): TimerEngineFactory =
            DefaultTimerEngineFactory(clock)

        /** Factory for Tabata engines; each session gets one scoped to its view model. */
        @Provides
        @Singleton
        fun provideTabataEngineFactory(clock: Clock): TabataEngineFactory =
            DefaultTabataEngineFactory(clock)

        /**
         * Resolves a workout request to an engine.
         *
         * The only binding that knows more than one kind of workout exists. Everything
         * downstream consumes the mode-blind `WorkoutEngine` interface.
         */
        @Provides
        @Singleton
        fun provideWorkoutEngineFactory(
            timerEngineFactory: TimerEngineFactory,
            tabataEngineFactory: TabataEngineFactory,
        ): WorkoutEngineFactory = DefaultWorkoutEngineFactory(timerEngineFactory, tabataEngineFactory)

        /**
         * Presets a testing build ships with, so a device check costs no picker work.
         *
         * Empty on the stable channel, which is what keeps them invisible to anyone but
         * a tester. Deciding it here rather than in the repository means the repository
         * never learns which build it is running in, and the channel stays read in one
         * place like every other build fact.
         */
        @Provides
        @Singleton
        fun provideBuiltInPresets(): BuiltInPresets = BuiltInPresets(
            if (dev.danielkindl.ocho.BuildConfig.BUILD_TYPE == "dev") DEVICE_CHECK_PRESETS else emptyList()
        )

        /** The single preferences store shared by settings and both preset repositories. */
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.dataStore

    }
}
