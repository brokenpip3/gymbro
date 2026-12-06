# Single-exercise JSON

Use **Import from JSON** on the Exercises screen to import one exercise. To export, open the exercise’s row menu and choose **Export as JSON**. The resulting UTF-8 file also works with **Import from file** in Settings.

```json
{
  "schemaVersion": 1,
  "scope": "exercises",
  "exercises": [
    {
      "id": 1,
      "name": "Bench Press",
      "notes": "Pause at the chest",
      "trackingMode": "strength",
      "createdAt": 1767225600000,
      "updatedAt": 1767225600000,
      "category": "Chest"
    }
  ]
}
```

The file requires `schemaVersion` set to `1`, `scope` set to `"exercises"`, and an `exercises` array with exactly one entry.

| Exercise field | Value |
| --- | --- |
| `id` | Positive 64-bit integer used in the file. Gymbro assigns new exercises a local ID. |
| `name` | Nonblank string. |
| `notes` | String or `null`. Include the field even when there are no notes. |
| `trackingMode` | `"strength"`, `"timed"`, or `"bodyweight"`. |
| `createdAt`, `updatedAt` | Integer timestamps in milliseconds since the Unix epoch. |
| `category` | Optional string or `null`. |

The backup arrays `schedules`, `scheduleExercises`, `workoutRuns`, `exerciseResults`, and `setResults` may be omitted or empty. Gymbro ignores unrecognized JSON keys. When the trimmed, case-insensitive name and tracking mode match an existing exercise, Gymbro keeps the local exercise and its metadata. Import leaves schedules and workout history intact.
