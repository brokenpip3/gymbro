package com.brokenpip3.gymbro.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.brokenpip3.gymbro.backup.GymbroBackupFileStorage
import com.brokenpip3.gymbro.backup.GymbroBackupStore
import com.brokenpip3.gymbro.ui.screens.exercises.ExerciseCreator
import com.brokenpip3.gymbro.ui.screens.exercises.ExerciseListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ExercisesRoute(
    repository: ExerciseCreator,
    backupStore: GymbroBackupStore,
    onCreateExercise: () -> Unit,
    onEditExercise: (Long) -> Unit,
    onOpenExerciseStats: (Long) -> Unit = {},
    groupByCategory: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val viewModel: ExerciseListViewModel =
        viewModel(
            factory =
                remember(repository) {
                    ExerciseListViewModelFactory(repository)
                },
        )
    val exercises by viewModel.exerciseRows.collectAsState()
    val listError by viewModel.listError.collectAsState()

    val transfer by viewModel.fileTransfer.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val resolver = LocalContext.current.contentResolver
    val storage = remember(resolver) { GymbroBackupFileStorage(resolver) }
    var pendingExportId by rememberSaveable { mutableStateOf<Long?>(null) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                viewModel.transferExerciseFile("Exercise import complete", "Unable to import exercise") {
                    withContext(Dispatchers.IO) { backupStore.importExerciseText(storage.read(uri.toString())) }
                }
            }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val exerciseId = pendingExportId
            pendingExportId = null
            if (uri != null && exerciseId != null) {
                viewModel.transferExerciseFile("Exercise exported", "Unable to export exercise") {
                    withContext(Dispatchers.IO) {
                        val json = backupStore.exportExerciseText(exerciseId)
                        storage.write(uri.toString(), json)
                    }
                }
            }
        }

    LaunchedEffect(transfer.message) {
        transfer.message?.let { message ->
            snackbar.showSnackbar(message)
            viewModel.clearFileTransferMessage(message)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ExercisesScreen(
            exercises = exercises,
            onCreateExercise = onCreateExercise,
            onEditExercise = onEditExercise,
            onOpenExerciseStats = onOpenExerciseStats,
            onDeleteExercise = viewModel::deleteExercise,
            onClearListError = viewModel::clearListError,
            listError = listError,
            groupByCategory = groupByCategory,
            onImportExercise = { importLauncher.launch(arrayOf("application/json")) },
            onExportExercise = { exerciseId ->
                pendingExportId = exerciseId
                exportLauncher.launch("gymbro-exercise-$exerciseId.json")
            },
            fileActionsEnabled = !transfer.isBusy,
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

internal class ExerciseListViewModelFactory(
    private val repository: ExerciseCreator,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExerciseListViewModel::class.java)) {
            return ExerciseListViewModel(repository = repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
