package com.brokenpip3.gymbro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.brokenpip3.gymbro.ui.settings.RestTimerEndAction
import com.brokenpip3.gymbro.ui.settings.WorkoutPreferences
import com.brokenpip3.gymbro.ui.settings.restDurationRange

@Composable
internal fun SettingsWorkoutSection(
    keepScreenOnDuringWorkouts: Boolean,
    onKeepScreenOnDuringWorkoutsChange: (Boolean) -> Unit,
    workoutPreferences: WorkoutPreferences,
    onWorkoutPreferencesChange: (WorkoutPreferences) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = "Keep screen on during workouts",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    if (keepScreenOnDuringWorkouts) {
                        "Screen stays on during workouts"
                    } else {
                        "Allow the screen to turn off normally"
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = keepScreenOnDuringWorkouts,
            onCheckedChange = onKeepScreenOnDuringWorkoutsChange,
            modifier = Modifier.testTag("keep-screen-on-workouts"),
        )
    }
    WorkoutPreferenceControls(workoutPreferences, onWorkoutPreferencesChange)
}

@Composable
private fun WorkoutPreferenceControls(
    options: WorkoutPreferences,
    onOptionsChange: (WorkoutPreferences) -> Unit,
) {
    var showDurationEditor by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkoutPreferenceSwitch(
            label = "Exercise lock",
            checked = options.exerciseLockEnabled,
            onCheckedChange = { onOptionsChange(options.copy(exerciseLockEnabled = it)) },
        )
        WorkoutPreferenceSwitch(
            label = "Rest timer",
            checked = options.restTimerEnabled,
            onCheckedChange = { onOptionsChange(options.copy(restTimerEnabled = it)) },
        )
        if (options.restTimerEnabled) {
            val minutes = options.restDurationSeconds / 60
            val seconds = (options.restDurationSeconds % 60).toString().padStart(2, '0')
            OutlinedButton(onClick = { showDurationEditor = true }) {
                Text(text = "Rest duration ($minutes:$seconds)")
            }
            Text(text = "When rest ends", style = MaterialTheme.typography.bodyMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                RestTimerEndAction.entries.forEachIndexed { index, action ->
                    SegmentedButton(
                        selected = options.restTimerEndAction == action,
                        onClick = { onOptionsChange(options.copy(restTimerEndAction = action)) },
                        shape = SegmentedButtonDefaults.itemShape(index, RestTimerEndAction.entries.size),
                    ) {
                        Text(text = if (action == RestTimerEndAction.Haptic) "Haptic feedback" else "Quiet")
                    }
                }
            }
            if (showDurationEditor) {
                RestDurationDialog(
                    initialSeconds = options.restDurationSeconds,
                    onDismiss = { showDurationEditor = false },
                    onSave = {
                        onOptionsChange(options.copy(restDurationSeconds = it))
                        showDurationEditor = false
                    },
                )
            }
        }
    }
}

@Composable
private fun WorkoutPreferenceSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
private fun RestDurationDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var durationText by rememberSaveable(initialSeconds) { mutableStateOf(initialSeconds.toString()) }
    val validDuration = durationText.toIntOrNull()?.takeIf { it in restDurationRange }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Rest duration") },
        text = {
            OutlinedTextField(
                value = durationText,
                onValueChange = { durationText = it },
                label = { Text(text = "Seconds") },
                supportingText = { Text(text = "1 to 3,600 seconds") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = validDuration == null,
            )
        },
        confirmButton = {
            TextButton(
                enabled = validDuration != null,
                onClick = { validDuration?.let(onSave) },
            ) {
                Text(text = "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        },
    )
}
