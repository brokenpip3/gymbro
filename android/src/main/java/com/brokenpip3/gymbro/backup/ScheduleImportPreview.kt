package com.brokenpip3.gymbro.backup

class ScheduleImportPreview internal constructor(
    internal val backup: GymbroBackup,
    val exercises: List<ScheduleExerciseImportMatch>,
) {
    val scheduleName: String get() = backup.schedules.single().name
    val rowCount: Int get() = backup.scheduleExercises.size
}

data class ScheduleExerciseImportMatch(
    val name: String,
    val trackingMode: String,
    val localId: Long?,
    val localName: String?,
)

sealed interface ScheduleImportResult {
    data object Imported : ScheduleImportResult

    data class ReviewAgain(
        val preview: ScheduleImportPreview,
    ) : ScheduleImportResult
}
