<p align="center"><img src="assets/brand/dapple-banner.png" alt="Dapple: a sun and open pages with the tagline Little moments, kept close." width="100%"></p>

<div align="center">

# Dapple

*Little moments, kept close.*

![Status: version 1 built](https://img.shields.io/badge/status-version%201%20built-E97867) ![Licence: MIT](https://img.shields.io/badge/licence-MIT-FFD978)

</div>

## Why

Most days hold small things worth keeping that never get written down. Typing them is a chore, and a notes app asks for more than a passing thought. Dapple lets you say it and move on.

You tap record, talk, and tap stop. The audio is saved first. Words are made from it afterwards, on the phone, while you get on with your day. Every recording is its own memory with its own date and time, and the original audio and the first transcript are never overwritten. If a word is wrong you fix it, and the machine's version stays one tap away.

Everything stays on the phone. The app has no internet permission, no account and no tracking. Your archive can leave only when you export it, as a zip that opens without Dapple.

## Principles

- Voice first. Typing is only for fixing words.
- Save the audio before anything else. Transcription never blocks saving.
- Offline always. The app has no internet permission.
- Every recording is its own memory. Originals are never overwritten.
- Your archive is yours: a documented zip you can open without Dapple.
- Calm by design. No streaks, reminders or scores.

## What it looks like

The name comes from a dapple: a patch of sunlight through leaves. Home shows today as a path of light, with the sun at the current hour (a moon at night, in tonight's real phase) and a spot of light for each memory at the hour it was spoken. Every memory takes its colour from the hour it was recorded.

<p align="center"><img src="assets/screenshots/screens.png" alt="Four Dapple screens: Home with the day path and record button, Memories grouped by day, a memory with its player and transcript, and a search for the word river" width="100%"></p>

## How it works

<p align="center"><img src="docs/diagrams/recording-to-transcript.svg" alt="Nine steps from tapping record to a saved transcript, with a failure branch" width="100%"></p>

Search finds words and exact phrases across every transcript, with a date filter. A calendar is a second way into Memories. Deleting moves a memory to Trash, and nothing is removed by a timer. An optional lock asks for your fingerprint, face or screen lock when the app opens. A widget starts a recording with one tap.

Speech recognition is Whisper, run on the phone by whisper.cpp. Three sizes can be chosen in Settings: Fast, More accurate and Most accurate.

## Architecture

<p align="center"><img src="docs/diagrams/architecture-layers.svg" alt="Dapple architecture in five layers: presentation, domain, data, engines and platform" width="100%"></p>

## Status

Version 1 is built and runs on a phone with Android 16. The release APK is lean: it carries no speech model, so you add one to the phone yourself (below). See [Verification](docs/ENGINEERING.md#verification) for what has and has not been checked on a device.

## Install

Get the APK from [Releases](https://github.com/varunaditya27/dapple-voice-journal/releases). Dapple has no internet permission, so it cannot download a speech model itself. You put one on the phone from a computer with [adb](https://developer.android.com/tools/adb), which comes with Android's platform-tools. On the phone, turn on Developer options and USB debugging, then plug it in and accept the prompt.

```bash
adb install dapple-1.0.0.apk

curl -L -O https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.en.bin
adb shell mkdir -p /sdcard/Android/data/com.varunaditya27.dapple/files/models
adb push ggml-tiny.en.bin /sdcard/Android/data/com.varunaditya27.dapple/files/models/
```

The `mkdir` is needed on a fresh install. Without it `adb push` fails with "Is a directory". Open Dapple, go to Settings and the model shows as installed. A recording made before a model is installed is still saved. Use retry in Settings to make its words once a model is there.

Pick one model, or push several and switch in Settings:

| Settings name | File | Size | Download |
| --- | --- | --- | --- |
| Fast | `ggml-tiny.en.bin` | 74 MiB | [link](https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny.en.bin) |
| More accurate | `ggml-base.en.bin` | 141 MiB | [link](https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.en.bin) |
| Most accurate | `ggml-large-v3-turbo-q5_0.bin` | 547 MiB | [link](https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-large-v3-turbo-q5_0.bin) |

Fast and More accurate are English only. Most accurate needs a phone with memory to spare; if it fails, switch back to a smaller one.

## Build it

You need JDK 17, the Android SDK with platform 37.1, NDK 29.0.14206865 and CMake 3.31.6.

```bash
git clone --recurse-submodules git@github.com:varunaditya27/dapple-voice-journal.git
./gradlew :app:assembleDebug
```

Speech models are not in the repository. [Engineering](docs/ENGINEERING.md#build-and-run) shows how to put one on a device.

## Documentation

- [Product](docs/PRODUCT.md): what Dapple does, screen by screen, and what is left out.
- [Design](docs/DESIGN.md): brand, colour, type, layout, depth and motion.
- [Engineering](docs/ENGINEERING.md): stack, data, recording, transcription, archive, build and verification.
- [Glossary](docs/glossary.md): the technical words, in plain language.
- [Brand assets](assets/brand): the mark and the banner.

## Contributing

This is a personal project. Open an issue to talk about a change before sending a pull request.

## Licence

[MIT](LICENSE). Third-party code and fonts are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

<div align="center">
<br>
<img src="assets/brand/dapple-mark.png" alt="Dapple mark" width="96">
<br>
<sub><i>Little moments, kept close.</i></sub>
</div>
