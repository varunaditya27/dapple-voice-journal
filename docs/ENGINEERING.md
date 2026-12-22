<div align="center">

# Engineering

How Dapple is built, why, and how to run it.

</div>

## Stack

| Part | Choice |
|---|---|
| Language and UI | Kotlin 2.5.0, Jetpack Compose (BOM 2026.12.00), Material 3 |
| Build | Android Gradle Plugin 9.5.3, Gradle 9.7.0, JDK 17, KSP 2.3.16 |
| Android levels | minSdk 26, targetSdk 37, compileSdk 37.1 |
| Database | Room 2.8.5 on the bundled SQLite driver (`androidx.sqlite` 2.7.1) |
| Audio playback | Media3 ExoPlayer 1.11.2 |
| Background work | WorkManager 2.12.0 |
| Widget | Glance 1.2.0 |
| Lock | AndroidX Biometric 1.4.0 |
| Settings | DataStore 1.3.0 |
| Archive | kotlinx.serialization 1.13.0, zip4j 2.12.0 |
| Speech to text | whisper.cpp v1.9.6 as a git submodule, built with CMake 3.31.6 and NDK 29.0.14206865 |
| Native targets | `arm64-v8a` and `x86_64` |

There is one Gradle module, `app`. Dependency injection is a hand-written container (`AppContainer`) because the app has few services and one process.

<p align="center"><img src="diagrams/tech-stack.png" alt="The Dapple tech stack: Jetpack Compose, Kotlin, SQLite, Android and whisper.cpp on the phone, with Gradle building it" width="100%"></p>

## Layers

<p align="center"><img src="diagrams/architecture-layers.svg" alt="Dapple architecture in five layers: presentation, domain, data, engines and platform" width="100%"></p>

Packages under `com.varunaditya27.dapple`:

| Package | Holds |
|---|---|
| `core` | Theme, colour, type, shared components, and the helpers for depth, motion and shared-element transitions |
| `domain` | Models and repository interfaces, with no Android types |
| `data` | Room, repositories, audio files, search, transcription, archive export and import, settings |
| `recording` | The recording state machine, the foreground service, the audio recorder |
| `security` | The app lock |
| `presentation` | One package per screen, each with its view model |
| `widget` | The Glance widget |

## Data

<p align="center"><img src="diagrams/data-model.svg" alt="Dapple database tables around the entries table" width="100%"></p>

- Every memory has a random UUID that never changes. It is the identity used in the database, on disk and in exports.
- Times are stored as UTC milliseconds plus the IANA zone name, the UTC offset and the local date at the time of recording. A memory keeps its original day even if the phone later changes zone.
- The first transcript is revision 1 and is never changed. An edit adds a higher revision. The current text is the highest one.
- Deleting moves an entry to Trash by setting `deletedAt`. Only "Delete forever" removes rows and files.

### Search

Search uses SQLite FTS5, a built-in full-text index. The index table `entry_fts` is created by raw SQL when the database is first made, because Room does not model virtual tables. SQL triggers keep it in step when a revision is added, a title changes or an entry is deleted. The phone's own SQLite may lack FTS5, so the app ships SQLite through the bundled driver.

A query is turned into FTS5 syntax by `FtsQuery`: words are joined with AND, quoted phrases are kept, the last word matches as a prefix, and operator characters typed by the user are neutralised so they cannot break the query.

## Recording

<p align="center"><img src="diagrams/recording-to-transcript.svg" alt="Nine steps from tapping record to a saved transcript, with a failure branch" width="100%"></p>

- `MediaRecorder` writes AAC in an ADTS stream to `archive/tmp/<id>.aac`. ADTS is chosen because every frame stands alone, so a file cut off by a crash still plays. An MP4 container is only valid once it is closed.
- On stop, the stream is copied without re-encoding into an M4A file with `MediaExtractor` and `MediaMuxer`, hashed with SHA-256, and moved atomically to `archive/audio/YYYY/MM/<id>.m4a`.
- Audio is 44.1 kHz mono at about 64 kbps. Whisper receives a 16 kHz copy made when transcribing. The original is never replaced.
- `RecordingManager` is a state machine: Idle, Preparing, Recording, Paused, Finalising, Saved, Failed. It checks free space before starting. The elapsed time uses a monotonic clock, and pauses are left out of the audio.
- `RecordingService` is a foreground service of type microphone. It holds audio focus, and a phone call pauses the recording. The notification has Pause, Stop and Discard.
- Drafts are rows in `recording_drafts`. On the next launch, any draft left by a crash is committed as an `INTERRUPTED` memory.

## Transcription

- `PcmDecoder` decodes the M4A with `MediaCodec`. A streaming windowed-sinc `Resampler` converts 44.1 kHz to 16 kHz as it goes, so a long recording never sits in memory as one array.
- `WhisperEngine` calls whisper.cpp through a small JNI bridge. Samples cross as a direct `ByteBuffer` of floats and the text returns as UTF-8 bytes.
- whisper.cpp is built with `GGML_BACKEND_DL` and `GGML_CPU_ALL_VARIANTS`, so the fastest CPU variant for the phone is picked at run time. For this the APK uses legacy native library packaging (`useLegacyPackaging = true`), which keeps the libraries as files that can be opened by name.
- `TranscriptionCoordinator` runs jobs one at a time and keeps the queue in the database. A failed job waits 30 seconds, then longer, for up to 3 attempts. A missing model fails at once with a clear message. `TranscriptionWorker` is the WorkManager entry point that restarts the queue after the process dies.
- `TranscriptCleaner` removes bracketed sound tags such as `[BLANK_AUDIO]`. `TitleGenerator` takes the first sentence, drops leading filler words and keeps at most eight words.
- Models are read from `Android/data/com.varunaditya27.dapple/files/models/ggml-<model>.bin`. They are pushed with adb in debug and release builds alike; no build bundles one.
- Three models are offered in Settings:

| Settings label | File | Size |
|---|---|---|
| Fast | `ggml-tiny.en.bin` | 75 MiB |
| More accurate | `ggml-base.en.bin` | 142 MiB |
| Most accurate | `ggml-large-v3-turbo-q5_0.bin` | 547 MiB |

The last is the large-v3-turbo model with 5-bit quantisation, about a third of the size of the unquantised file (547 MiB against 1.5 GiB). It is multilingual, so the JNI bridge forces the language to English. The file used in testing matched the SHA-256 published by the model host.

## Archive format

The export is a zip with a documented layout called PAIF, version 1. The same description ships inside every archive as `README.md`; its source is [`app/src/main/res/raw/paif_readme.md`](../app/src/main/res/raw/paif_readme.md).

- `manifest.json` lists the SHA-256 and size of every other file.
- `entries.jsonl` has one memory per line.
- `transcripts/<id>.json` holds all revisions of a memory.
- `audio/<id>.m4a` is the original recording.
- `markdown/` has a readable copy of each memory.

A password is optional and uses AES-256 through zip4j. Export re-reads the finished zip and checks every file against the manifest before it reports success. Import checks the format version, the path of every file, every UUID and every checksum. It skips memories that already exist and never overwrites one. "Check my recordings" in Settings reports missing or damaged audio, memories without audio and files that belong to nothing.

## Privacy

- Four permissions: record audio, foreground service, foreground service microphone, and notifications. There is no internet permission.
- Android's cloud backup of the app is turned off. The user exports a zip instead.
- The lock asks for a fingerprint, face or screen lock when the app opens, or after a delay of 0, 1, 5 or 15 minutes. It does not encrypt files. Device credentials are accepted on Android 11 and newer. The recording screen is left out of the lock so a recording in progress is not interrupted.

## Build and run

Needs JDK 17, the Android SDK with platform 37.1, NDK 29.0.14206865 and CMake 3.31.6.

```bash
git clone --recurse-submodules git@github.com:varunaditya27/dapple-voice-journal.git
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Instrumented tests run on a device or emulator with `./gradlew :app:connectedDebugAndroidTest`. They uninstall the app first, so never run them on a phone that holds real memories or pushed models.

For transcription in a debug build, push a model:

```bash
adb push ggml-tiny.en.bin /sdcard/Android/data/com.varunaditya27.dapple/files/models/
```

The other two files are in the same list of models published with whisper.cpp.

## Verification

Run on a OnePlus phone with Android 16 and on an Android 15 emulator, December 2026.

| Area | Result |
|---|---|
| Unit tests | 35 pass |
| Instrumented tests | 20 pass on the emulator: repository, job queue, archive round trip, password, tampering, unsafe paths |
| Lint | 0 errors, 7 warnings |
| Recording, pause, stop | Pass on the phone. Files are valid AAC at 44.1 kHz |
| Crash recovery | Pass. A recording killed mid-way came back as interrupted and played |
| Discard | Pass. No file, draft or service left behind |
| Transcription | Pass on the phone with `tiny.en`, about 2.5 s for 9 to 15 s of speech. Pass on the emulator with `large-v3-turbo-q5_0`: an 11 s public speech clip came back word for word in about 36 s, which says nothing about phone speed |
| Playback, search, calendar, Trash, transcript edit | Pass on the phone |
| Import through the file picker | Pass on the emulator |
| Touch targets, dark mode, text at 1.6 times | Checked on the emulator for the main screens. No target under 48 dp |
| App lock | Pass on the emulator with a screen PIN: on, cold start asks, PIN opens, off |
| Release build with R8 | Installs and opens on the emulator |

Not yet checked on a device: unlocking with a fingerprint, exporting through the file picker, how the widget looks on the home screen, TalkBack, memory use and speed of `large-v3-turbo-q5_0` on the phone, the three models against each other on real speech, very large font sizes, and recording through phone calls beyond the audio focus path. The emulator renders without a graphics chip, so animations were checked only as stills and short recordings: the light burst after saving and the sideways tab slide were not seen in motion, and the row-to-player stretch was not seen at all.

## Known limits

- The bar waveform in the player is computed when a memory opens and is skipped for recordings over 15 minutes.
- `large-v3-turbo-q5_0` is a 547 MiB file, so it needs at least that much free memory and probably more. whisper.cpp publishes no memory figure for it. A phone that cannot spare it fails the job, and the user can choose a smaller model.
- Whisper decides what a word is. Names and unusual words will sometimes be wrong, which is why transcripts can be edited.
