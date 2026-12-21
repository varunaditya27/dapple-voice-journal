# Engineering, Data and Acceptance Specification — Dapple V1

## 1. Platform and architecture

Native Android application:
- Kotlin.
- Jetpack Compose with customised Material 3.
- MVVM and repository pattern.
- Room/SQLite.
- DataStore for preferences.
- Android MediaRecorder for capture.
- Android Media3 for playback.
- WorkManager for persistent deferred work and retries.
- A microphone foreground service for ongoing recording.
- SQLite FTS5 for local full-text search.
- Android BiometricPrompt for optional app lock.
- Jetpack Glance for the home-screen widget.
- Manual dependency wiring initially; no DI framework required for V1.

Use one Android application module with clear package boundaries. Do not create unnecessary modules or infrastructure.

Initial minimum SDK: API 26, subject to dependency validation. Target the latest stable Android SDK available at implementation time.

## 2. Suggested package boundaries

- `core/design`: theme, tokens, reusable UI components and motion.
- `core/time`: timestamp and timezone utilities.
- `core/audio`: shared audio primitives.
- `data/local`: Room database, entities, DAOs and migrations.
- `data/audio`: file storage and audio metadata.
- `data/transcription`: local engine integration and job persistence.
- `data/search`: FTS indexing and queries.
- `data/export`: archive import/export and validation.
- `data/repository`: repository implementations.
- `domain`: models, repository contracts and use cases.
- `recording`: recording manager, foreground service and state.
- `presentation`: navigation, Home, Recording, Memories, Entry, Search and Settings.

The UI must not directly access Room DAOs or manipulate audio files.

## 3. Data model

Minimum persistent concepts:

### JournalEntry
- Stable UUID.
- Optional/editable title.
- Lifecycle status.
- Created and updated UTC timestamps.
- Recording start/end UTC timestamps.
- Original timezone ID and UTC offset.
- Original local calendar date.
- Language (`en` for V1).
- Soft-delete state and deletion timestamp.
- Schema version.

### AudioAsset
- Stable ID and owning entry ID.
- Relative path inside app-private storage.
- MIME/container and codec metadata.
- Duration in milliseconds.
- File size.
- Optional SHA-256 checksum.
- Integrity/availability status.

### TranscriptRevision
- Stable ID and owning entry ID.
- Monotonically increasing revision number.
- Text.
- Whether it is the original machine transcription.
- Creation timestamp.
- Engine/model metadata for original transcription.
- User edits must create a new revision; never overwrite the original.

### EntryEvent
- Stable event ID and entry ID.
- Event type.
- UTC occurrence timestamp.
- Small structured details payload where necessary.

Use explicit foreign keys, indices and database transactions. Preserve deleted records in Trash. Audio is stored as files, never as SQLite BLOBs.

## 4. Timekeeping

- Store event timestamps as UTC epoch milliseconds or an equivalent unambiguous UTC representation.
- Store the IANA timezone ID and UTC offset observed at capture.
- Preserve the original local date/time context even if the device timezone later changes.
- Use a monotonic clock for elapsed recording duration.
- Never calculate duration by subtracting wall-clock timestamps.
- Editing an entry must not change its original capture timestamp.
- Multiple entries on the same local date are expected and remain independent.

## 5. Audio capture and lifecycle

Use AAC audio in an M4A container, subject to device compatibility testing.

Store audio in app-private internal storage. Use a temporary file while recording, then finalise, validate and move it to its permanent unique-ID path. Commit the entry/audio metadata only after the file is safely finalised. Use recoverable draft metadata so an interrupted recording can be detected after process death or restart.

The recording subsystem must be shared by the in-app control and widget.

Recording states:
- Idle
- Preparing
- Recording
- Paused
- Finalising
- Saved
- Failed

Transcription states:
- Pending
- Processing
- Completed
- Failed
- Retry pending

Do not conflate recording state with transcription state.

### Lifecycle and interruption requirements

- Recording continues while the screen is locked or the app is backgrounded when Android permits it.
- Use a microphone foreground service with the correct service type and permissions for supported Android versions.
- Start recording from an allowed, user-initiated foreground interaction.
- Show a persistent notification while recording.
- Handle calls, audio focus changes, permission revocation, low storage and recorder errors.
- On interruption, preserve the valid captured portion and make its status clear.
- Do not promise recovery of audio that Android or hardware never committed; recover every valid temporary file that can be safely recovered.
- Never attempt to bypass Android background microphone restrictions.

## 6. Local transcription

Use whisper.cpp as the initial local inference implementation behind a `TranscriptionEngine` abstraction.

Benchmark `tiny.en` and `base.en` on the target device using representative English recordings. Select the model based on measured transcription quality, latency, RAM, battery and thermal behaviour. Keep the selected model available locally from installation; first-run internet download must not be required.

Requirements:
- No remote ASR.
- No network access.
- Inference never runs on the main thread.
- Persist job state and retry after recoverable failure/restart.
- Save original transcript as immutable revision 1.
- Retain audio after success or failure.
- Generate an editable title with simple deterministic local processing; no LLM dependency.
- Process jobs serially initially to limit resource pressure.

WorkManager is for durable deferred processing/retry, not a guarantee of immediate execution. Start immediate post-recording processing through an appropriate in-process/background execution path and persist enough state to resume safely.

## 7. Search

Use SQLite FTS5 for local transcript search.

- Index current transcript text.
- Update the index transactionally when a user creates a new transcript revision.
- Exclude trashed entries from normal results.
- Support phrase and multi-term queries.
- Return snippets and entry IDs.
- No remote search, embeddings or vector database.

## 8. Storage, trash and integrity

Suggested internal layout:

`files/archive/audio/YYYY/MM/<entry-id>.m4a`

Temporary recordings live in a separate temporary directory and are reconciled at startup.

Deletion is soft deletion:
- Hide from normal archive and search.
- Retain database records, transcript revisions and audio.
- Restore without changing original capture metadata.
- Permanent deletion removes associated files and records only after explicit user confirmation.
- Empty Trash is explicit and irreversible.

Provide an integrity check for missing audio, orphaned files, broken references and checksum mismatches. Provide a storage-usage view.

## 9. Export and interchange format

Define a documented, versioned Personal Archive Interchange Format (PAIF). It is an export contract, not a dependency on NovaAI.

A complete export contains:
- `manifest.json`
- `entries.jsonl`
- Per-entry transcript revision data (or equivalent fully documented representation).
- Original audio files.
- README/schema documentation.
- File checksums and export metadata.

Export must preserve stable IDs, timestamps, timezone context, original transcripts, edited revisions and audio references.

Support JSON and JSONL as machine-readable representations and Markdown as a human-readable representation. Package complete exports as a user-selected archive file. Use Android's Storage Access Framework for user-controlled destinations.

An export must be validated before reporting success. Import support must validate schema version, IDs, paths and checksums before accepting data. Do not silently overwrite existing entries.

Future NovaAI ingestion must be able to retain provenance from each derived memory to its source entry. Dapple itself does not perform AI memory extraction in V1.

## 10. Privacy and offline guarantees

- Do not request the INTERNET permission.
- No accounts, remote APIs, cloud sync, analytics, advertising or telemetry.
- No automatic cloud backup.
- Explicitly configure Android backup behaviour so private archive data is not unintentionally uploaded through device backup.
- Audio remains in app-private storage.
- Optional biometric lock uses Android BiometricPrompt; do not store biometric credentials.
- Provide user-initiated export and optional encrypted archive export.
- Explain that uninstalling or losing the device can destroy local data unless the user has exported a backup.
- No location, contacts, camera or unrelated permissions.

## 11. Home-screen widget

Use Jetpack Glance. The widget is a quick-entry point, not a separate recording implementation.

- Provide a clear quick-record action.
- Launch a compliant, user-visible recording flow.
- Reuse the shared RecordingManager/service and state.
- Reflect active recording state where platform/widget update limits permit.
- Respect foreground-service launch restrictions, especially on Android 14+.
- Test on the target device and current Android versions.

## 12. Biometric lock

- Optional and disabled until configured by the user.
- Use Android BiometricPrompt and supported device credential fallback.
- Configurable relock timeout.
- Do not implement custom biometric storage.
- Handle unavailable biometrics and authentication cancellation gracefully.
- Protect app UI access; do not claim that this encrypts files at rest unless file/database encryption is separately implemented and verified.

## 13. Permissions

Request only what is required:
- `RECORD_AUDIO`.
- Foreground-service permissions required by the target SDK and microphone service type.
- Notification permission where required by Android version and notification behaviour.

Do not request broad storage, location, contacts, camera or internet access. Use app-private storage and the Storage Access Framework for user-selected export destinations.

## 14. Reliability and acceptance criteria

### Recording
- Start/stop works through tap interaction.
- Pause/resume works.
- Multiple independent recordings per day work.
- Audio is finalised, validated and playable.
- Screen lock and app backgrounding are handled.
- Calls and audio interruptions are handled gracefully.
- Valid interrupted recordings are recoverable.
- Duration uses monotonic timing.
- Transcription failure never loses audio.

### Transcription
- Works in airplane mode, including first launch/model availability.
- Starts automatically after audio is saved.
- Runs off the main thread.
- Jobs survive app process restart and can retry.
- Original transcript is immutable.
- Edits create revisions.
- Titles are editable and have a fallback.

### Archive and search
- Newest-first timeline and date grouping work.
- Multiple entries per day remain separate.
- Calendar date navigation works.
- Playback and transcript detail work.
- Offline full-text search and date filtering work.
- Trash restore and permanent deletion work as specified.

### Widget and biometric
- Widget launches the same recording lifecycle.
- No unauthorised background recording is attempted.
- Optional biometric lock and timeout work.
- Recording state is clearly communicated.

### Data and privacy
- Database migrations preserve existing data.
- Export includes all referenced audio and transcript revisions.
- Checksums and manifest validate.
- IDs and timestamp context survive export/import.
- No network permission or network dependency exists.
- Android backup behaviour is explicitly configured.
- No unrelated permissions are requested.

### Quality
- No normal-flow crashes in recording, playback, transcription or archive browsing.
- Large archives remain responsive.
- No blocking inference on the main thread.
- Light, dark and system themes work.
- Accessibility, font scaling and reduced-motion settings are respected.
- Storage failures and permission revocation have clear recovery paths.

## 15. Implementation order

1. Project foundation, theme, navigation, Room schema and storage.
2. Recording lifecycle, foreground service, file finalisation, timestamps and recovery.
3. Local transcription, persistent jobs, transcript revisions and title generation.
4. Timeline, detail, playback, calendar, search and Trash.
5. Widget, biometric lock, export/import and integrity validation.
6. Accessibility, themes, animation, performance and device testing.

Do not start with AI features or visual polish that depends on unproven recording behaviour. First prove that Dapple can reliably capture and preserve audio.
