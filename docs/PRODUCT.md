# Product Requirements — Dapple V1

## 1. Product intent

Dapple is a minimal, friendly, offline-first Android journaling application whose primary interaction is voice capture. It preserves everyday thoughts, ideas, experiences and reflections as independent, timestamped entries.

Dapple is not a productivity tracker, social network, chatbot or sophisticated AI journal. Capture should be effortless and should never create guilt or obligations.

### Product principles

- Voice-first; typing is only a fallback for correcting or editing text.
- Save the original audio before transcription.
- Automatically transcribe each completed recording on-device.
- Keep separate recordings as separate entries, including multiple entries on one day.
- Preserve original data and make the archive portable.
- Keep the interface calm, bright, friendly and uncomplicated.

## 2. Fixed V1 decisions

| Area | Decision |
|---|---|
| Product name | Dapple |
| Tagline | Little moments, kept close. |
| Brand phrase | Keep the little things. |
| Platform | Native Android |
| Connectivity | Fully offline; no network permission or network dependency |
| Capture language | English |
| Recording interaction | Tap to start; tap to stop |
| Recording controls | Pause and resume are supported |
| Transcription | Automatically starts after audio is safely saved |
| Transcription engine | Bundled, local Whisper implementation; benchmark `tiny.en` and `base.en` |
| Titles | Simple deterministic title derived from transcript; editable |
| Failed transcription title | Date/time-based fallback |
| Archive | Chronological timeline, newest first |
| Calendar | Secondary browsing mode |
| Search | Local keyword and phrase search |
| Biometric lock | Optional |
| Deletion | Move to recoverable Trash |
| Home-screen widget | Included in V1; quick recording entry point |
| Backup | User-initiated archive export; no automatic cloud backup |
| AI features | No chat, summaries, mood analysis or semantic search in V1 |
| Future interoperability | Versioned, documented export format suitable for NovaAI ingestion |

## 3. Main navigation and screens

Use three primary destinations:

1. **Home** — greeting, date, prominent record action and recent memories.
2. **Memories** — chronological archive, date grouping and calendar access.
3. **Search** — local transcript search and date filtering.

Settings are reached through a small settings affordance, not a fourth primary destination.

### Home

- Show a friendly greeting and current local date.
- Provide one obvious, large recording action.
- Show a small recent-memories section.
- Provide access to the archive and settings.
- Do not hard-code a person's name. If a display name is supported, it must be locally configurable and optional.
- Avoid dashboards, statistics-heavy layouts, streaks and motivational prompts.

### Recording

- One tap starts recording; another tap stops it.
- Pause and resume are available but secondary.
- Show elapsed time and a waveform based on actual microphone amplitude.
- Show an obvious recording state and persistent Android notification.
- Allow the user to leave the screen while recording continues, subject to Android's foreground-service rules.
- Discarding an active recording requires explicit confirmation.
- After stopping, show a saved/processing state. Saving must not wait for transcription.

### Archive

- Default to a newest-first chronological timeline.
- Group entries by local calendar date.
- Keep every recording as an independent entry.
- Each row shows title, local time, duration and a short transcript preview or transcription state.
- Calendar browsing is an alternate way to jump to a date, not the default home of the archive.

### Entry detail

Show:
- Editable title.
- Full current transcript.
- Original audio playback.
- Original recording date/time and duration.
- Transcription status.
- Access to transcript revision history.
- Delete action that moves the entry to Trash.

The original transcription must remain distinguishable from the current user-edited transcript.

### Search

- Search transcript text locally.
- Support ordinary words, multiple terms and quoted phrases.
- Show matching snippets and navigate to the source entry.
- Support date filtering.
- No embeddings, remote search or vector database.

### Trash

- Deleted entries disappear from the regular archive and search results.
- Keep entry metadata, transcript revisions and audio recoverable.
- Allow restore, permanent deletion and explicit empty-trash.
- Permanent deletion must clearly warn that it cannot be undone.
- Do not permanently delete entries merely because a timer elapsed. Retention policy must be user-visible and must not silently destroy data.

### Settings

Keep settings small. Include:
- Theme: system, light or dark.
- Optional biometric lock and timeout.
- Storage usage.
- Transcription model/status and retry for failed jobs.
- Export/backup.
- Trash management.
- Privacy/about information.

## 4. Recording and transcription user flow

1. User taps Record from Home or the widget.
2. Dapple creates a draft with a stable unique ID and records start time, timezone and UTC offset.
3. Audio recording begins through the shared recording subsystem.
4. Timer uses a monotonic clock; wall-clock timestamps are stored separately.
5. User taps Stop.
6. Dapple finalises the audio file, validates it and commits the audio asset and entry metadata.
7. The saved entry appears in the archive immediately.
8. A persistent local transcription job runs automatically.
9. On success, save the original transcript as revision 1, index it for search and generate a simple editable title.
10. On failure, retain the audio, mark transcription failed and expose Retry. Use a date/time title until transcription succeeds.

Transcription must never be on the critical path for saving a recording.

## 5. Titles and text editing

- Generate a concise, content-relevant title using deterministic local text processing.
- Do not require an LLM.
- Do not rewrite, summarise or stylistically polish the transcript.
- Titles are editable.
- User transcript edits create a new revision; never overwrite the original transcript.
- The current transcript is searchable. Original transcript search may be included if it can be implemented without confusing results.

## 6. Widget

The V1 home-screen widget provides a compact quick-record action. It must invoke the same recording manager and lifecycle as the main application. It must not implement a second recorder.

The widget should:
- Launch the app into recording or a compliant recording confirmation flow.
- Reflect active recording state where supported.
- Respect Android background microphone and foreground-service restrictions.
- Never attempt silent or unauthorised background recording.

## 7. Out of scope

- Cloud synchronisation or accounts.
- Remote transcription or any mandatory internet access.
- AI chatbot, AI summaries or automatic life-story generation.
- Mood or sentiment detection.
- Location tracking.
- Social sharing, collaboration or followers.
- Streaks, points, reminders to journal or guilt-based engagement.
- Complex mandatory tags/categories/templates.
- Semantic search, embeddings and vector databases.
- Multi-device synchronisation.
