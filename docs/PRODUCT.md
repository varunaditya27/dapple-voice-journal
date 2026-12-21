<div align="center">

# Product

What Dapple is, what each screen does, and what is left out of version 1.

</div>

## Purpose

Dapple is a voice journal for Android. You tap record, talk, tap stop, and carry on. The recording is saved first, then turned into text on the phone in the background. Every recording is its own memory with its own date and time.

It is not a habit tracker, a social app or a chatbot. Nothing in it should make you feel behind.

## Decided for version 1

| Area | Decision |
|---|---|
| Name and tagline | Dapple. Little moments, kept close. |
| Platform | Android 8.0 and newer, native |
| Network | None. The app has no internet permission |
| Language | English |
| Recording | Tap to start, tap to stop, pause and resume |
| Discarding | Available while recording, always behind a confirmation |
| Transcription | Starts by itself once the audio is safely saved. Runs on the phone with Whisper |
| Titles | Taken from the first sentence of the transcript. Editable. A date and time title if transcription fails |
| Archive | Newest first, grouped by day. A calendar is a second way in |
| Search | Words and quoted phrases, with a date filter |
| Lock | Optional. Fingerprint, face or screen lock |
| Deleting | Goes to Trash. Nothing is removed by a timer |
| Widget | One tap opens the app and starts recording |
| Backup | You export a zip when you want one. A password is optional |
| AI features | None in version 1 |

Deferred: which Whisper model ships inside the release build. Three work today and are chosen in Settings: Fast (`tiny.en`), More accurate (`base.en`) and Most accurate (`large-v3-turbo-q5_0`, the biggest and slowest). The one to bundle is picked once they have been compared on real speech on a phone.

## Screens

Three places in the bottom bar: **Home**, **Memories** and **Search**. Settings sits behind the small gear on Home.

**Home.** A greeting, today's date, and one card holding today as a path of light with the record button under it. On the path, a sun at the current time (a moon at night, in tonight's real phase) and a spot of light for each memory at the hour it was recorded. Below are the last few memories. A name is shown only if you type one in Settings. No streaks, no statistics.

**Recording.** A large timer, a waveform drawn from the real microphone level, and three controls: discard, stop, pause. A notification stays up while recording, so it can continue with the screen off. When you stop, the screen says the memory is saved and that the words are on the way.

**Memories.** One row per recording with a title, the time, the length and a line of the transcript or its state. The calendar icon jumps to a date.

**Memory.** The title (tap to edit), the player, and the transcript on a page. If words could not be made, a Retry button appears with a short plain hint. Editing the transcript creates a new revision and keeps the original. The memory can be moved to Trash from here.

**Search.** Matches are highlighted inside the transcript text. A date picker narrows the results.

**Trash.** Restore, delete forever, or empty the whole Trash. Both deleting actions ask first and say they cannot be undone.

**Settings.** Theme, optional name, lock and its delay, the speech model and whether its file is installed, retry for memories without words, storage used, save a backup, restore from a backup, a check of your recordings, Trash and a privacy note.

## From tap to transcript

1. Tap record on Home, or on the widget.
2. A draft is written to the database with the start time, time zone and UTC offset.
3. The recording service captures audio. The timer uses a clock that ignores changes to the phone's date.
4. Stop. The audio is sealed into a file, checked and stored. The memory appears in Memories at once.
5. A transcription job is queued. It survives the app being closed or the phone restarting.
6. When it finishes, the original transcript is stored as revision 1, indexed for search, and a title is made.
7. If it fails, the audio is untouched and Retry appears.

Saving never waits for transcription.

## The widget

The widget shows a record button. Tapping it opens Dapple and starts a recording from a visible screen, because Android does not allow an app to start microphone recording from the background. While recording, the widget shows "Recording" and opens the recording screen.

## Left out of version 1

Accounts, cloud sync, sharing, remote transcription, chat, summaries, mood detection, location, reminders, tags, templates, semantic search and syncing between devices.
