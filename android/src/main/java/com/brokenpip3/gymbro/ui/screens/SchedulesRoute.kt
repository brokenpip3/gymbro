package com.brokenpip3.gymbro.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.brokenpip3.gymbro.backup.GymbroBackupFileStorage
import com.brokenpip3.gymbro.backup.GymbroBackupStore
import com.brokenpip3.gymbro.backup.ScheduleImportPreview
import com.brokenpip3.gymbro.ui.screens.schedules.ScheduleCreator
import com.brokenpip3.gymbro.ui.screens.schedules.ScheduleFileViewModel
import com.brokenpip3.gymbro.ui.screens.schedules.ScheduleListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SchedulesRoute(
    repository: ScheduleCreator,
    backupStore: GymbroBackupStore,
    onCreateSchedule: () -> Unit,
    onOpenSchedule: (Long) -> Unit,
    onEditSchedule: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ScheduleListViewModel =
        viewModel(
            factory =
                remember(repository) {
                    ScheduleListViewModelFactory(repository)
                },
        )
    val scheduleRows by viewModel.scheduleRows.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val listError by viewModel.listError.collectAsState()

    val fileViewModel: ScheduleFileViewModel = viewModel()
    val fileState by fileViewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val resolver = LocalContext.current.contentResolver
    val storage = remember(resolver) { GymbroBackupFileStorage(resolver) }
    var pendingImport by rememberSaveable { mutableStateOf(false) }
    var pendingExportId by rememberSaveable { mutableStateOf<Long?>(null) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            pendingImport = false
            if (uri != null) {
                fileViewModel.preview {
                    withContext(Dispatchers.IO) { backupStore.previewScheduleImport(storage.read(uri.toString())) }
                }
            }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val scheduleId = pendingExportId
            pendingExportId = null
            if (uri != null && scheduleId != null) {
                fileViewModel.export {
                    withContext(Dispatchers.IO) {
                        val json = backupStore.exportScheduleText(scheduleId)
                        storage.write(uri.toString(), json)
                    }
                }
            }
        }

    val snackbarMessage = fileState.message.takeIf { fileState.preview == null }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { message ->
            snackbar.showSnackbar(message)
            fileViewModel.clearMessage(message)
        }
    }

    fileState.preview?.let { preview ->
        ScheduleImportReview(
            preview = preview,
            busy = fileState.busy,
            reviewChanged = fileState.reviewChanged,
            errorMessage = fileState.message,
            onCancel = fileViewModel::cancelReview,
            onConfirm = { fileViewModel.confirm(backupStore::confirmScheduleImport) },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        SchedulesScreen(
            schedules = scheduleRows,
            onCreateSchedule = onCreateSchedule,
            onOpenSchedule = onOpenSchedule,
            onEditSchedule = onEditSchedule,
            onDeleteSchedule = viewModel::deleteSchedule,
            onClearListError = viewModel::clearListError,
            isLoading = isLoading,
            listError = listError,
            onImportSchedule = {
                pendingImport = true
                importLauncher.launch(arrayOf("application/json"))
            },
            onExportSchedule = { scheduleId ->
                pendingExportId = scheduleId
                exportLauncher.launch("gymbro-schedule-$scheduleId.json")
            },
            fileActionsEnabled = !fileState.busy && !pendingImport && pendingExportId == null,
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun ScheduleImportReview(
    preview: ScheduleImportPreview,
    busy: Boolean,
    reviewChanged: Boolean,
    errorMessage: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Import ${preview.scheduleName}?")
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(text = "Schedule rows: ${preview.rowCount} · Exercises: ${preview.exercises.size}")
                }
                if (reviewChanged) {
                    item { Text(text = "Exercise matches changed. Review them before importing.") }
                }
                items(preview.exercises) { exercise ->
                    Column {
                        Text(text = exercise.name, style = MaterialTheme.typography.titleSmall)
                        Text(text = exercise.trackingMode.replaceFirstChar { it.uppercase() })
                        Text(
                            text =
                                exercise.localName?.let { "Link to existing exercise: $it" }
                                    ?: "Create new exercise",
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) {
                Text(text = if (busy) "Importing…" else "Import schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !busy) {
                Text(text = "Cancel")
            }
        },
    )
}

internal class ScheduleListViewModelFactory(
    private val repository: ScheduleCreator,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScheduleListViewModel::class.java)) {
            return ScheduleListViewModel(repository = repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
