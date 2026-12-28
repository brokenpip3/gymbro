package com.brokenpip3.gymbro.ui.screens.workout

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.brokenpip3.gymbro.ui.settings.RestTimerEndAction
import com.brokenpip3.gymbro.ui.settings.WorkoutPreferences
import kotlinx.coroutines.delay

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L

internal data class WorkoutRestCountdown(
    val runId: Long,
    val deadline: Long,
    val durationMillis: Long,
) {
    internal fun remainingMillis(now: Long): Long = (deadline - now).coerceIn(0L, durationMillis)
}

internal class WorkoutRestTimerState(
    initialCountdown: WorkoutRestCountdown? = null,
) {
    var countdown by mutableStateOf(initialCountdown)
        private set

    fun start(
        runId: Long,
        durationSeconds: Int,
    ) {
        val durationMillis = durationSeconds * MILLIS_PER_SECOND
        countdown = WorkoutRestCountdown(runId, SystemClock.elapsedRealtime() + durationMillis, durationMillis)
    }

    fun clear() {
        countdown = null
    }
}

@Composable
internal fun rememberWorkoutRestTimerState(
    preferences: WorkoutPreferences,
    activeRunId: Long?,
): WorkoutRestTimerState {
    val state = rememberSaveable(saver = workoutRestTimerSaver) { WorkoutRestTimerState() }
    val countdown = state.countdown
    val view = LocalView.current
    val endAction by rememberUpdatedState(preferences.restTimerEndAction)

    LaunchedEffect(countdown, preferences.restTimerEnabled, activeRunId) {
        if (!preferences.restTimerEnabled || (activeRunId != null && countdown?.runId != activeRunId)) {
            state.clear()
        } else if (countdown != null) {
            delay(countdown.remainingMillis(SystemClock.elapsedRealtime()))
            if (state.countdown == countdown) {
                state.clear()
                if (countdown.runId == activeRunId && endAction == RestTimerEndAction.Haptic && view.hasWindowFocus()) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
        }
    }
    return state
}

private val workoutRestTimerSaver =
    listSaver<WorkoutRestTimerState, Long>(
        save = { state ->
            state.countdown?.let { listOf(it.runId, it.deadline, it.durationMillis) }.orEmpty()
        },
        restore = { saved ->
            WorkoutRestTimerState(
                saved.takeIf { it.size == 3 }?.let { WorkoutRestCountdown(it[0], it[1], it[2]) },
            )
        },
    )

@Composable
internal fun WorkoutRestTimer(
    countdown: WorkoutRestCountdown,
    onDismiss: () -> Unit,
) {
    var remainingMillis by remember(countdown) {
        mutableLongStateOf(countdown.remainingMillis(SystemClock.elapsedRealtime()))
    }
    LaunchedEffect(countdown) {
        while (remainingMillis > 0L) {
            delay((remainingMillis - 1) % MILLIS_PER_SECOND + 1)
            remainingMillis = countdown.remainingMillis(SystemClock.elapsedRealtime())
        }
    }

    if (remainingMillis > 0L) {
        val totalSeconds = (remainingMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
        val minutes = (totalSeconds / SECONDS_PER_MINUTE).toString().padStart(2, '0')
        val seconds = (totalSeconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Rest", style = MaterialTheme.typography.labelMedium)
                    Text("$minutes:$seconds", style = MaterialTheme.typography.headlineSmall)
                }
                LinearProgressIndicator(
                    progress = { remainingMillis.toFloat() / countdown.durationMillis },
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text("Skip")
                }
            }
        }
    }
}
