# Single-schedule JSON

Choose **Export as JSON** in a schedule’s row menu to save the schedule and its exercise definitions as one UTF-8 file. Choose **Import from JSON** on the Schedules screen to review and import it. A schedule needs at least one exercise row to be exported.

```json
{
  "schemaVersion": 1,
  "scope": "exercises_schedules",
  "schedules": [
    {
      "id": 10,
      "name": "Push Day",
      "notes": null,
      "createdAt": 1767225600000,
      "updatedAt": 1767225600000
    }
  ],
  "exercises": [
    {
      "id": 20,
      "name": "Bench Press",
      "notes": null,
      "trackingMode": "strength",
      "createdAt": 1767225600000,
      "updatedAt": 1767225600000,
      "category": "Chest"
    }
  ],
  "scheduleExercises": [
    {
      "id": 30,
      "scheduleId": 10,
      "exerciseId": 20,
      "sortOrder": 0,
      "targetSets": 3,
      "targetReps": 8,
      "targetWeight": 60.0,
      "targetDurationSeconds": null,
      "targetDistance": null
    }
  ]
}
```

Include exactly one schedule, one or more rows, and one definition for every exercise ID referenced by those rows. IDs are positive integers local to the file. Repeat an exercise by adding another row with the same `exerciseId` and a different nonnegative `sortOrder`. Include each target field and use `null` for unset targets. Names must be nonblank. Notes can be a string or `null`, and timestamps are Unix epoch milliseconds. For exercise fields and tracking modes, see the [exercise JSON format](exercise-json.md). The optional arrays `workoutRuns`, `exerciseResults`, and `setResults` must be empty if present.

The review shows which exercises will link to existing local entries and which will be created. Gymbro links by name after trimming surrounding whitespace and ignoring case, with an exact tracking-mode match. Local exercise metadata stays intact. A schedule with the same normalized name blocks import. Confirmation saves the new schedule, its rows, and any new exercises in one transaction.
