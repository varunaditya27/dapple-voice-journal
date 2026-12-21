# Dapple archive (PAIF, version 1)

This folder is a complete copy of a Dapple journal. PAIF stands for Personal Archive Interchange
Format. It is plain files, so any tool can read it without Dapple.

## Files

| Path | Content |
|---|---|
| `manifest.json` | Format name and version, export time, and the SHA-256 checksum and size of every other file. |
| `entries.jsonl` | One JSON object per line, one line per memory. |
| `transcripts/<id>.json` | Every transcript revision of one memory, oldest first. |
| `audio/<id>.m4a` | The original recording (AAC in an M4A container). Never re-encoded. |
| `markdown/<date>_<id>.md` | A readable copy of each memory. Not used when importing. |
| `README.md` | This file. |

## entries.jsonl

Each line has: `id` (UUID), `title`, `titleEdited`, `status` (`SAVED` or `INTERRUPTED`), `createdAt`,
`updatedAt`, `recordingStartedAt`, `recordingEndedAt` (milliseconds since 1970 UTC), `timezoneId`
(IANA name such as `Asia/Kolkata`) and `utcOffsetSeconds` as they were when recording, `localDate`
(`YYYY-MM-DD` in that time zone), `language`, `deletedAt` (null unless the memory was in Trash),
`transcriptionState`, `audio` (`id`, `path`, `mimeType`, `codec`, `durationMs`, `sizeBytes`, `sha256`),
`transcriptFile`, and `events` (`id`, `type`, `occurredAt`, `details`).

## Transcripts

Revision 1 with `isOriginal: true` is the machine transcript and is never changed. Later revisions
are the person's edits. The current text of a memory is its highest revision number.

## Rules for readers

- Check every file against its checksum in `manifest.json` before trusting it.
- Use `id` as the stable identity of a memory. Importing the same archive twice must not create duplicates.
- `formatVersion` changes only when the layout changes in a way old readers cannot handle.
- A memory's `id` and the `recordingStartedAt` / `timezoneId` pair are provenance: keep them if you derive anything from a memory.
