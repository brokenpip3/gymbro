package com.brokenpip3.gymbro.ui.screens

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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.brokenpip3.gymbro.data.entities.ExerciseEntity
import com.brokenpip3.gymbro.domain.TrackingMode
import com.brokenpip3.gymbro.ui.components.CategoryChip
import com.brokenpip3.gymbro.ui.components.EmptyState
import com.brokenpip3.gymbro.ui.components.GymbroIcons
import com.brokenpip3.gymbro.ui.components.GymbroListTextRole
import com.brokenpip3.gymbro.ui.components.color
import com.brokenpip3.gymbro.ui.rememberKeyboardDismissal
import com.brokenpip3.gymbro.ui.screens.exercises.ExerciseListItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
@Suppress("LongParameterList")
fun ExercisesScreen(
    exercises: List<ExerciseListItem>,
    onCreateExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
    onOpenExerciseStats: (Long) -> Unit = {},
    onDeleteExercise: (Long) -> Unit,
    onClearListError: () -> Unit = {},
    modifier: Modifier = Modifier,
    listError: String? = null,
    groupByCategory: Boolean = false,
    onImportExercise: () -> Unit = {},
    onExportExercise: (Long) -> Unit = {},
    fileActionsEnabled: Boolean = true,
) {
    var pendingDelete by remember { mutableStateOf<ExerciseListItem?>(null) }

    pendingDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = "Delete exercise?") },
            text = { Text(text = "Existing workout history will keep its saved snapshots.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteExercise(exercise.exercise.id)
                    },
                ) {
                    Text(text = "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = "Cancel")
                }
            },
        )
    }

    if (exercises.isEmpty()) {
        ExerciseEmptyState(
            onCreateExercise = onCreateExercise,
            onImportExercise = onImportExercise,
            fileActionsEnabled = fileActionsEnabled,
            listError = listError,
            onClearListError = onClearListError,
            modifier = modifier,
        )
    } else {
        ExerciseList(
            exercises = exercises,
            onCreateExercise = onCreateExercise,
            onEditExercise = onEditExercise,
            onOpenExerciseStats = onOpenExerciseStats,
            onRequestDelete = { exercise -> pendingDelete = exercise },
            onImportExercise = onImportExercise,
            onExportExercise = onExportExercise,
            fileActionsEnabled = fileActionsEnabled,
            onClearListError = onClearListError,
            listError = listError,
            groupByCategory = groupByCategory,
            modifier = modifier,
        )
    }
}

@Composable
private fun ExerciseEmptyState(
    onCreateExercise: () -> Unit,
    onImportExercise: () -> Unit,
    fileActionsEnabled: Boolean,
    listError: String?,
    onClearListError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        icon = GymbroIcons.Exercises,
        title = "No exercises yet",
        body = "Build your exercise library before creating schedules.",
        actionLabel = "Create Exercise",
        onAction = onCreateExercise,
        modifier = modifier.fillMaxSize(),
        errorMessage = listError,
        onDismissError = onClearListError,
        secondaryAction = {
            TextButton(onClick = onImportExercise, enabled = fileActionsEnabled) {
                Text(text = "Import from JSON")
            }
        },
    )
}

@Composable
@Suppress("LongParameterList")
private fun ExerciseList(
    exercises: List<ExerciseListItem>,
    onCreateExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
    onOpenExerciseStats: (Long) -> Unit,
    onRequestDelete: (ExerciseListItem) -> Unit,
    onExportExercise: (Long) -> Unit,
    fileActionsEnabled: Boolean,
    onImportExercise: () -> Unit,
    onClearListError: () -> Unit,
    listError: String?,
    groupByCategory: Boolean,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    val keyboardDismissal = rememberKeyboardDismissal()
    val visibleExercises = filterExerciseRows(exercises, searchQuery)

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
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = "Search exercises") },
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
                    onClick = onCreateExercise,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Create Exercise")
                }

                TextButton(
                    onClick = onImportExercise,
                    enabled = fileActionsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Import from JSON")
                }

                listError?.let { error ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                if (visibleExercises.isEmpty()) {
                    Text(
                        text = "No exercises match your search.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        val listEntries = buildExerciseListEntries(visibleExercises, groupByCategory)
        items(
            items = listEntries,
            key = { entry ->
                when (entry) {
                    is ExerciseListEntry.Header -> "header:${entry.label.lowercase()}"
                    is ExerciseListEntry.Row -> entry.row.exercise.id
                }
            },
        ) { entry ->
            when (entry) {
                is ExerciseListEntry.Header -> ExerciseGroupHeader(label = entry.label)
                is ExerciseListEntry.Row ->
                    ExerciseListItemRow(
                        row = entry.row,
                        onEditExercise = onEditExercise,
                        onOpenExerciseStats = onOpenExerciseStats,
                        onRequestDelete = onRequestDelete,
                        onExportExercise = onExportExercise,
                        fileActionsEnabled = fileActionsEnabled,
                    )
            }
        }
    }
}

internal const val UNCATEGORIZED_GROUP_LABEL = "Uncategorized"

internal sealed interface ExerciseListEntry {
    data class Header(
        val label: String,
    ) : ExerciseListEntry

    data class Row(
        val row: ExerciseListItem,
    ) : ExerciseListEntry
}

internal fun buildExerciseListEntries(
    rows: List<ExerciseListItem>,
    groupByCategory: Boolean,
): List<ExerciseListEntry> {
    if (!groupByCategory) {
        return rows.map { row -> ExerciseListEntry.Row(row) }
    }

    fun normalizedCategory(row: ExerciseListItem): String? {
        val trimmed = row.exercise.category?.trim() ?: return null
        return trimmed.ifBlank { null }
    }

    val spellingsByKey =
        rows
            .mapNotNull(::normalizedCategory)
            .groupBy { it.lowercase() }
            .mapValues { (_, variants) -> variants.min() }
    val entries = mutableListOf<ExerciseListEntry>()
    spellingsByKey.keys.sorted().forEach { key ->
        entries += ExerciseListEntry.Header(spellingsByKey.getValue(key))
        rows
            .filter { row -> normalizedCategory(row)?.lowercase() == key }
            .sortedBy { row -> row.exercise.name.lowercase() }
            .forEach { row -> entries += ExerciseListEntry.Row(row) }
    }
    val uncategorized = rows.filter { row -> normalizedCategory(row) == null }
    if (uncategorized.isNotEmpty()) {
        entries += ExerciseListEntry.Header(UNCATEGORIZED_GROUP_LABEL)
        uncategorized
            .sortedBy { row -> row.exercise.name.lowercase() }
            .forEach { row -> entries += ExerciseListEntry.Row(row) }
    }
    return entries
}

@Composable
private fun ExerciseGroupHeader(
    label: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.padding(top = 8.dp),
    )
}

@Composable
private fun ExerciseListItemRow(
    row: ExerciseListItem,
    onEditExercise: (Long) -> Unit,
    onOpenExerciseStats: (Long) -> Unit,
    onRequestDelete: (ExerciseListItem) -> Unit,
    onExportExercise: (Long) -> Unit,
    fileActionsEnabled: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        tonalElevation = 1.dp,
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = row.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GymbroListTextRole.Title.color(MaterialTheme.colorScheme),
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.exercise.category?.let { category ->
                        CategoryChip(category = category)
                    }
                    Text(
                        text = row.exercise.trackingModeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = GymbroListTextRole.Subtitle.color(MaterialTheme.colorScheme),
                    )
                    ExerciseUsageText(row)
                    row.exercise.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = GymbroListTextRole.Notes.color(MaterialTheme.colorScheme),
                        )
                    }
                }
            },
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onOpenExerciseStats(row.exercise.id) }) {
                        Icon(
                            imageVector = GymbroIcons.Results,
                            contentDescription = "View stats for ${row.exercise.name}",
                        )
                    }
                    ExerciseRowMenu(
                        name = row.exercise.name,
                        onEdit = { onEditExercise(row.exercise.id) },
                        onExport = { onExportExercise(row.exercise.id) },
                        onDelete = { onRequestDelete(row) },
                        exportEnabled = fileActionsEnabled,
                    )
                }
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
private fun ExerciseRowMenu(
    name: String,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    exportEnabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(imageVector = GymbroIcons.More, contentDescription = "Actions for $name")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = "Edit") },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(text = "Export as JSON") },
                enabled = exportEnabled,
                onClick = {
                    expanded = false
                    onExport()
                },
            )
            DropdownMenuItem(
                text = { Text(text = "Delete") },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

internal fun filterExerciseRows(
    rows: List<ExerciseListItem>,
    query: String,
): List<ExerciseListItem> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isBlank()) return rows

    return rows.filter { row ->
        row.exercise.name.contains(normalizedQuery, ignoreCase = true) ||
            row.exercise.notes?.contains(normalizedQuery, ignoreCase = true) == true ||
            row.exercise.category?.contains(normalizedQuery, ignoreCase = true) == true
    }
}

@Composable
private fun ExerciseUsageText(row: ExerciseListItem) {
    when {
        row.sessionCount > 0 && row.lastCompletedAt != null -> {
            Text(
                text = "${row.sessionCount} sessions · Last ${row.lastCompletedAt.formatExerciseDate()}",
                style = MaterialTheme.typography.bodySmall,
                color = GymbroListTextRole.Metadata.color(MaterialTheme.colorScheme),
            )
        }

        row.sessionCount > 0 -> {
            Text(
                text = "${row.sessionCount} sessions",
                style = MaterialTheme.typography.bodySmall,
                color = GymbroListTextRole.Metadata.color(MaterialTheme.colorScheme),
            )
        }

        else -> {
            Text(
                text = "Not used yet",
                style = MaterialTheme.typography.bodySmall,
                color = GymbroListTextRole.Metadata.color(MaterialTheme.colorScheme),
            )
        }
    }
}

private val ExerciseEntity.trackingModeLabel: String
    get() =
        when (trackingMode) {
            TrackingMode.Strength.databaseValue -> "Strength"
            TrackingMode.Timed.databaseValue -> "Timed"
            TrackingMode.Bodyweight.databaseValue -> "Bodyweight"
            else ->
                trackingMode.replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase() else char.toString()
                }
        }

private val EXERCISE_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d")

@Suppress("ktlint:standard:function-expression-body")
private fun Long.formatExerciseDate(): String {
    val instant = Instant.ofEpochMilli(this)
    val zonedDate = instant.atZone(ZoneId.systemDefault())
    return EXERCISE_DATE_FORMATTER.format(zonedDate)
}
