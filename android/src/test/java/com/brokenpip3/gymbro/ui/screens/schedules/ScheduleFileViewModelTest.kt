package com.brokenpip3.gymbro.ui.screens.schedules

import com.brokenpip3.gymbro.backup.BackupSchedule
import com.brokenpip3.gymbro.backup.GymbroBackup
import com.brokenpip3.gymbro.backup.InvalidBackupException
import com.brokenpip3.gymbro.backup.ScheduleExerciseImportMatch
import com.brokenpip3.gymbro.backup.ScheduleImportPreview
import com.brokenpip3.gymbro.backup.ScheduleImportResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleFileViewModelTest {
    @Test
    fun failedConfirmationKeepsTheReviewAvailableForRetry() =
        runTest {
            val viewModel = ScheduleFileViewModel(this)
            val initial = schedulePreview()
            val refreshed = schedulePreview(localId = 3)
            viewModel.preview { initial }
            advanceUntilIdle()
            viewModel.confirm { ScheduleImportResult.ReviewAgain(refreshed) }
            advanceUntilIdle()

            viewModel.confirm { throw InvalidBackupException("A schedule named Push Day already exists") }
            advanceUntilIdle()

            assertEquals(refreshed, viewModel.state.value.preview)
            assertEquals(true, viewModel.state.value.reviewChanged)
            assertEquals(false, viewModel.state.value.busy)
            assertEquals("A schedule named Push Day already exists", viewModel.state.value.message)

            viewModel.confirm { ScheduleImportResult.Imported }
            advanceUntilIdle()
            assertNull(viewModel.state.value.preview)
            assertEquals("Schedule imported", viewModel.state.value.message)
        }

    @Test
    fun cancelClearsThePreviewAndPreventsConfirmation() =
        runTest {
            val viewModel = ScheduleFileViewModel(this)
            viewModel.preview { schedulePreview() }
            advanceUntilIdle()

            viewModel.cancelReview()
            viewModel.confirm { error("A canceled import cannot be confirmed") }
            advanceUntilIdle()

            assertNull(viewModel.state.value.preview)
        }

    @Test
    fun aChangedMatchRequiresAnotherConfirmation() =
        runTest {
            val viewModel = ScheduleFileViewModel(this)
            val linked = schedulePreview(localId = 3)
            viewModel.preview { schedulePreview() }
            advanceUntilIdle()

            var attempts = 0
            viewModel.confirm {
                attempts++
                ScheduleImportResult.ReviewAgain(linked)
            }
            viewModel.confirm { error("An import is already in progress") }
            advanceUntilIdle()

            assertEquals(1, attempts)
            assertEquals(linked, viewModel.state.value.preview)
            assertEquals(true, viewModel.state.value.reviewChanged)
            viewModel.confirm {
                assertEquals(linked, it)
                ScheduleImportResult.Imported
            }
            advanceUntilIdle()

            assertNull(viewModel.state.value.preview)
            assertEquals("Schedule imported", viewModel.state.value.message)
        }
}

private fun schedulePreview(localId: Long? = null): ScheduleImportPreview =
    ScheduleImportPreview(
        GymbroBackup(schemaVersion = 1, schedules = listOf(BackupSchedule(1, "Push Day", null, 0, 0))),
        listOf(ScheduleExerciseImportMatch("Bench Press", "strength", localId, localId?.let { "Bench Press" })),
    )
