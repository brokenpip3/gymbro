package com.brokenpip3.gymbro.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.brokenpip3.gymbro.ui.components.DefinitionRowMenu
import com.brokenpip3.gymbro.ui.components.EmptyState
import com.brokenpip3.gymbro.ui.components.GymbroIcons
import com.brokenpip3.gymbro.ui.components.GymbroListTextRole
import com.brokenpip3.gymbro.ui.components.color
import com.brokenpip3.gymbro.ui.rememberKeyboardDismissal
import com.brokenpip3.gymbro.ui.screens.schedules.ScheduleListItem

@Composable
@Suppress("LongParameterList")
fun SchedulesScreen(
    schedules: List<ScheduleListItem>,
    onCreateSchedule: () -> Unit,
    onOpenSchedule: (Long) -> Unit,
    onEditSchedule: (Long) -> Unit = {},
    onDeleteSchedule: (Long) -> Unit = {},
    onClearListError: () -> Unit = {},
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    listError: String? = null,
    onImportSchedule: () -> Unit = {},
    onExportSchedule: (Long) -> Unit = {},
    fileActionsEnabled: Boolean = true,
) {
    var pendingDelete by remember { mutableStateOf<ScheduleListItem?>(null) }

    pendingDelete?.let { row ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text =
                        if (row.isActiveWorkout) {
                            "Workout in progress"
                        } else {
                            "Delete schedule?"
                        },
                )
            },
            text = {
                Text(
                    text =
                        if (row.isActiveWorkout) {
                            "Finish or discard this workout before deleting its schedule."
                        } else {
                            "Workout history will keep its saved snapshots."
                        },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (row.isActiveWorkout) {
                            pendingDelete = null
                        } else {
                            pendingDelete = null
                            onDeleteSchedule(row.schedule.id)
                        }
                    },
                ) {
                    Text(text = if (row.isActiveWorkout) "Close" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = if (row.isActiveWorkout) "Keep workout" else "Cancel")
                }
            },
        )
    }

    if (isLoading) {
        ScheduleLoadingState(modifier = modifier)
    } else if (schedules.isEmpty()) {
        ScheduleEmptyState(
            onCreateSchedule = onCreateSchedule,
            onImportSchedule = onImportSchedule,
            fileActionsEnabled = fileActionsEnabled,
            listError = listError,
            onClearListError = onClearListError,
            modifier = modifier,
        )
    } else {
        ScheduleList(
            schedules = schedules,
            onCreateSchedule = onCreateSchedule,
            onOpenSchedule = onOpenSchedule,
            onEditSchedule = onEditSchedule,
            onRequestDelete = { schedule -> pendingDelete = schedule },
            onImportSchedule = onImportSchedule,
            onExportSchedule = onExportSchedule,
            fileActionsEnabled = fileActionsEnabled,
            onClearListError = onClearListError,
            listError = listError,
            modifier = modifier,
        )
    }
}

@Composable
private fun ScheduleLoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ScheduleEmptyState(
    onCreateSchedule: () -> Unit,
    onImportSchedule: () -> Unit,
    fileActionsEnabled: Boolean,
    listError: String?,
    onClearListError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        icon = GymbroIcons.Schedules,
        title = "No schedules yet",
        body = "Create your first schedule to plan your workouts.",
        actionLabel = "Create Schedule",
        onAction = onCreateSchedule,
        modifier = modifier.fillMaxSize(),
        errorMessage = listError,
        onDismissError = onClearListError,
        secondaryAction = {
            TextButton(onClick = onImportSchedule, enabled = fileActionsEnabled) {
                Text(text = "Import from JSON")
            }
        },
    )
}

@Composable
@Suppress("LongParameterList")
private fun ScheduleList(
    schedules: List<ScheduleListItem>,
    onCreateSchedule: () -> Unit,
    onOpenSchedule: (Long) -> Unit,
    onEditSchedule: (Long) -> Unit,
    onRequestDelete: (ScheduleListItem) -> Unit,
    onExportSchedule: (Long) -> Unit,
    fileActionsEnabled: Boolean,
    onImportSchedule: () -> Unit,
    onClearListError: () -> Unit,
    listError: String?,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val keyboardDismissal = rememberKeyboardDismissal()
    val visibleSchedules = filterScheduleRows(schedules, searchQuery)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().testTag("schedule-search"),
                    label = { Text(text = "Search schedules") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboardDismissal.dismiss() }),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(onClick = { searchQuery = "" }) {
                                Text(text = "Clear")
                            }
                        }
                    },
                )
                Button(
                    onClick = onCreateSchedule,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Create Schedule")
                }

                TextButton(
                    onClick = onImportSchedule,
                    enabled = fileActionsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Import from JSON")
                }

                if (visibleSchedules.isEmpty()) {
                    Text(
                        text = "No schedules match your search.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                listError?.let { error ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearListError) {
                            Text(text = "Dismiss")
                        }
                    }
                }
            }
        }

        items(
            items = visibleSchedules,
            key = { row -> row.schedule.id },
        ) { row ->
            ScheduleListRow(
                row = row,
                onOpenSchedule = onOpenSchedule,
                onEditSchedule = onEditSchedule,
                onRequestDelete = onRequestDelete,
                onExportSchedule = onExportSchedule,
                fileActionsEnabled = fileActionsEnabled,
            )
        }
    }
}

@Composable
private fun ScheduleListRow(
    row: ScheduleListItem,
    onOpenSchedule: (Long) -> Unit,
    onEditSchedule: (Long) -> Unit,
    onRequestDelete: (ScheduleListItem) -> Unit,
    onExportSchedule: (Long) -> Unit,
    fileActionsEnabled: Boolean,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onOpenSchedule(row.schedule.id) },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        tonalElevation = 1.dp,
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = row.schedule.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GymbroListTextRole.Title.color(MaterialTheme.colorScheme),
                )
            },
            supportingContent = { ScheduleRowSupportingText(row) },
            trailingContent = {
                DefinitionRowMenu(
                    name = row.schedule.name,
                    onEdit = { onEditSchedule(row.schedule.id) },
                    onExport = { onExportSchedule(row.schedule.id) },
                    onDelete = { onRequestDelete(row) },
                    exportEnabled = fileActionsEnabled && row.exerciseCount > 0,
                    exportUnavailableMessage =
                        "Add an exercise to export this schedule".takeIf { row.exerciseCount == 0 },
                )
            },
            colors =
                ListItemDefaults.colors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    headlineColor = GymbroListTextRole.Title.color(MaterialTheme.colorScheme),
                    supportingColor = GymbroListTextRole.Metadata.color(MaterialTheme.colorScheme),
                ),
        )
    }
}

@Composable
private fun ScheduleRowSupportingText(row: ScheduleListItem) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        row.schedule.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            Text(
                text = notes,
                style = MaterialTheme.typography.bodyMedium,
                color = GymbroListTextRole.Notes.color(MaterialTheme.colorScheme),
            )
        }

        Text(
            text = scheduleRowMetadata(row),
            style = MaterialTheme.typography.bodySmall,
            color = GymbroListTextRole.Metadata.color(MaterialTheme.colorScheme),
        )

        scheduleRowStatusLabel(row)?.let { statusLabel ->
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = GymbroListTextRole.Status.color(MaterialTheme.colorScheme),
            )
        }
    }
}

internal fun scheduleRowMetadata(row: ScheduleListItem): String =
    listOfNotNull(
        row.exerciseCountLabel,
        row.lastCompletedLabel,
    ).joinToString(separator = " · ")

internal fun scheduleRowStatusLabel(row: ScheduleListItem): String? = "Active workout".takeIf { row.isActiveWorkout }

internal fun filterScheduleRows(
    rows: List<ScheduleListItem>,
    query: String,
): List<ScheduleListItem> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isBlank()) return rows

    return rows.filter { row ->
        row.schedule.name.contains(normalizedQuery, ignoreCase = true) ||
            row.schedule.notes?.contains(normalizedQuery, ignoreCase = true) == true
    }
}
