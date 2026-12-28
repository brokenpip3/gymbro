package com.brokenpip3.gymbro.ui.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ExerciseListSettings {
    val groupExercisesByCategory: StateFlow<Boolean>
    val keepScreenOnDuringWorkouts: StateFlow<Boolean>
    val workoutPreferences: StateFlow<WorkoutPreferences>

    fun setGroupExercisesByCategory(enabled: Boolean)

    fun setKeepScreenOnDuringWorkouts(enabled: Boolean)

    fun setWorkoutPreferences(options: WorkoutPreferences)
}

enum class RestTimerEndAction {
    Quiet,
    Haptic,
}

data class WorkoutPreferences(
    val restTimerEnabled: Boolean = false,
    val restDurationSeconds: Int = DEFAULT_REST_DURATION_SECONDS,
    val restTimerEndAction: RestTimerEndAction = RestTimerEndAction.Quiet,
    val exerciseLockEnabled: Boolean = true,
)

internal const val DEFAULT_REST_DURATION_SECONDS = 90
internal val restDurationRange = 1..3600

class SharedPreferencesExerciseListSettings(
    context: Context,
) : ExerciseListSettings {
    private val preferences =
        context.applicationContext.getSharedPreferences(
            SETTINGS_PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
    private val _groupExercisesByCategory =
        MutableStateFlow(preferences.getBoolean(GROUP_EXERCISES_KEY, false))
    private val _keepScreenOnDuringWorkouts =
        MutableStateFlow(preferences.getBoolean(KEEP_SCREEN_ON_DURING_WORKOUTS_KEY, false))

    private val _workoutPreferences =
        MutableStateFlow(
            WorkoutPreferences(
                restTimerEnabled = preferences.getBoolean(REST_TIMER_ENABLED_KEY, false),
                restDurationSeconds =
                    preferences
                        .getInt(REST_DURATION_SECONDS_KEY, DEFAULT_REST_DURATION_SECONDS)
                        .takeIf { it in restDurationRange } ?: DEFAULT_REST_DURATION_SECONDS,
                restTimerEndAction =
                    RestTimerEndAction.entries.firstOrNull {
                        it.name == preferences.getString(REST_TIMER_END_ACTION_KEY, null)
                    } ?: RestTimerEndAction.Quiet,
                exerciseLockEnabled = preferences.getBoolean(EXERCISE_LOCK_ENABLED_KEY, true),
            ),
        )

    override val workoutPreferences: StateFlow<WorkoutPreferences> = _workoutPreferences.asStateFlow()

    override val groupExercisesByCategory: StateFlow<Boolean> =
        _groupExercisesByCategory.asStateFlow()
    override val keepScreenOnDuringWorkouts: StateFlow<Boolean> =
        _keepScreenOnDuringWorkouts.asStateFlow()

    override fun setGroupExercisesByCategory(enabled: Boolean) {
        preferences
            .edit()
            .putBoolean(GROUP_EXERCISES_KEY, enabled)
            .apply()
        _groupExercisesByCategory.value = enabled
    }

    override fun setKeepScreenOnDuringWorkouts(enabled: Boolean) {
        preferences
            .edit()
            .putBoolean(KEEP_SCREEN_ON_DURING_WORKOUTS_KEY, enabled)
            .apply()
        _keepScreenOnDuringWorkouts.value = enabled
    }

    override fun setWorkoutPreferences(options: WorkoutPreferences) {
        require(options.restDurationSeconds in restDurationRange)
        preferences
            .edit()
            .putBoolean(REST_TIMER_ENABLED_KEY, options.restTimerEnabled)
            .putInt(REST_DURATION_SECONDS_KEY, options.restDurationSeconds)
            .putString(REST_TIMER_END_ACTION_KEY, options.restTimerEndAction.name)
            .putBoolean(EXERCISE_LOCK_ENABLED_KEY, options.exerciseLockEnabled)
            .apply()
        _workoutPreferences.value = options
    }
}

internal const val SETTINGS_PREFERENCES_NAME = "gymbro.settings"
internal const val GROUP_EXERCISES_KEY = "group_exercises_by_category"
internal const val KEEP_SCREEN_ON_DURING_WORKOUTS_KEY = "keep_screen_on_during_workouts"
private const val REST_TIMER_ENABLED_KEY = "rest_timer_enabled"
private const val REST_DURATION_SECONDS_KEY = "rest_duration_seconds"
private const val REST_TIMER_END_ACTION_KEY = "rest_timer_end_action"
private const val EXERCISE_LOCK_ENABLED_KEY = "exercise_lock_enabled"
