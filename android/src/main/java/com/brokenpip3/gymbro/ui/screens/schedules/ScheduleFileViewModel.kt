package com.brokenpip3.gymbro.ui.screens.schedules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brokenpip3.gymbro.backup.InvalidBackupException
import com.brokenpip3.gymbro.backup.ScheduleImportPreview
import com.brokenpip3.gymbro.backup.ScheduleImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ScheduleFileState(
    val preview: ScheduleImportPreview? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val reviewChanged: Boolean = false,
)

internal class ScheduleFileViewModel(
    coroutineScope: CoroutineScope? = null,
) : ViewModel() {
    private val scope = coroutineScope ?: viewModelScope
    private val _state = MutableStateFlow(ScheduleFileState())
    val state = _state.asStateFlow()

    fun preview(load: suspend () -> ScheduleImportPreview) {
        runTransfer("Unable to read schedule file") { ScheduleFileState(preview = load()) }
    }

    fun confirm(applyImport: suspend (ScheduleImportPreview) -> ScheduleImportResult) {
        val preview = _state.value.preview ?: return
        runTransfer("Unable to import schedule") {
            when (val result = applyImport(preview)) {
                ScheduleImportResult.Imported -> ScheduleFileState(message = "Schedule imported")
                is ScheduleImportResult.ReviewAgain -> ScheduleFileState(preview = result.preview, reviewChanged = true)
            }
        }
    }

    fun export(save: suspend () -> Unit) {
        runTransfer("Unable to export schedule") {
            save()
            ScheduleFileState(message = "Schedule exported")
        }
    }

    fun cancelReview() {
        _state.update { if (it.busy) it else ScheduleFileState() }
    }

    fun clearMessage(message: String) {
        _state.update { if (it.message == message) it.copy(message = null) else it }
    }

    private fun runTransfer(
        failureMessage: String,
        operation: suspend () -> ScheduleFileState,
    ) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        scope.launch {
            _state.value =
                runCatching { operation() }.getOrElse { failure ->
                    if (failure is CancellationException) {
                        _state.update { it.copy(busy = false) }
                        throw failure
                    }
                    _state.value.copy(
                        busy = false,
                        message = (failure as? InvalidBackupException)?.message ?: failureMessage,
                    )
                }
        }
    }
}
