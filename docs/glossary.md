<div align="center">

# Glossary

Plain meanings of the technical words used in these docs, with a source for each.

</div>

| Term | Meaning | Source |
|---|---|---|
| AAC | A common way to compress audio. Dapple records speech as AAC at about 64 kbps. | [MediaRecorder](https://developer.android.com/reference/android/media/MediaRecorder) |
| ADTS | A way to write AAC where every small chunk carries its own header. A file cut off by a crash still plays up to the cut. | [ADTS](https://wiki.multimedia.cx/index.php/ADTS) |
| M4A | An audio file that holds AAC inside an MP4 container. It is only valid once the file is closed, so Dapple converts to it after recording ends. | [MediaMuxer](https://developer.android.com/reference/android/media/MediaMuxer) |
| ABI | The kind of processor code an Android phone runs, for example `arm64-v8a`. Native code must be built for each one. | [Android ABIs](https://developer.android.com/ndk/guides/abis) |
| Audio focus | Android's way of letting apps take turns with sound. A phone call takes focus and Dapple pauses. | [Audio focus](https://developer.android.com/media/optimize/audio-focus) |
| Biometric prompt | The system dialog that asks for a fingerprint, face or screen lock. | [Biometric auth](https://developer.android.com/identity/sign-in/biometric-auth) |
| Compose | Android's toolkit for building screens from Kotlin functions. | [Compose](https://developer.android.com/compose) |
| Foreground service | A task Android lets keep running with a visible notification. Recording uses one so it continues with the screen off. | [Foreground services](https://developer.android.com/develop/background-work/services/fgs) |
| FTS5 | SQLite's full-text search. It builds an index of words so a search does not read every transcript. | [FTS5](https://www.sqlite.org/fts5.html) |
| Glance | A library for building home-screen widgets with Compose. | [Glance](https://developer.android.com/develop/ui/compose/glance) |
| IANA time zone | The standard name of a time zone, such as `Asia/Kolkata`. Dapple stores it with every memory. | [IANA](https://www.iana.org/time-zones) |
| JNI | The bridge that lets Kotlin call C++ code. It carries audio to whisper.cpp and text back. | [JNI tips](https://developer.android.com/ndk/guides/jni-tips) |
| Monotonic clock | A clock that only moves forward and ignores changes to the phone's date. It keeps the recording timer honest. | [SystemClock](https://developer.android.com/reference/android/os/SystemClock) |
| PAIF | Dapple's own archive layout, version 1: a zip with a manifest, one line per memory, transcripts, audio and readable copies. Its layout is written in the README inside every export. | [`paif_readme.md`](../app/src/main/res/raw/paif_readme.md) |
| Quantisation | Storing a model's numbers with fewer bits so the file and its memory use shrink. `q5_0` uses five bits. Some accuracy is lost. | [whisper.cpp](https://github.com/ggml-org/whisper.cpp) |
| R8 | The tool that shrinks and renames code in a release build. | [Shrink code](https://developer.android.com/build/shrink-code) |
| Resampling | Changing audio from one rate to another. Whisper wants 16,000 samples a second and Dapple records 44,100. | [Whisper paper](https://arxiv.org/abs/2212.04356) |
| Revision | One saved version of a transcript. Revision 1 is the machine's and is never changed. | Defined in this project |
| Room | Android's library for storing data in SQLite. | [Room](https://developer.android.com/training/data-storage/room) |
| SHA-256 | A fingerprint of a file. If one byte changes, the fingerprint changes. Dapple uses it to prove audio is not damaged. | [FIPS 180-4](https://csrc.nist.gov/pubs/fips/180-4/upd1/final) |
| Shared element | A shape that moves from one screen to the next instead of one disappearing and another appearing. A memory's coloured circle flies into the play button this way. | [Shared elements](https://developer.android.com/develop/ui/compose/animation/shared-elements) |
| Spring | A way to animate movement that follows physics: it can overshoot and settle, and can be interrupted. Dapple uses Material's spring settings. | [Material motion](https://m3.material.io/styles/motion/overview/how-it-works) |
| Storage Access Framework | The system file picker. The app asks for a file or a place to save, and the user chooses. | [Document provider](https://developer.android.com/guide/topics/providers/document-provider) |
| Submodule | A Git repository kept inside another one at a fixed version. whisper.cpp is one. | [Git submodules](https://git-scm.com/book/en/v2/Git-Tools-Submodules) |
| UUID | A random identifier that is unique in practice. Every memory has one. | [RFC 9562](https://www.rfc-editor.org/rfc/rfc9562) |
| ViewModel | An object that holds a screen's state so it survives rotation. | [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) |
| Whisper | A speech recognition model published by OpenAI. `tiny.en` and `base.en` are two sizes trained for English; `large-v3-turbo` is a large multilingual one. Smaller is faster, larger is more accurate. | [Whisper paper](https://arxiv.org/abs/2212.04356) |
| whisper.cpp | A C++ program that runs Whisper on a phone's processor, with no network. | [whisper.cpp](https://github.com/ggml-org/whisper.cpp) |
| WorkManager | Android's library for background jobs that survive the app closing or the phone restarting. | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) |
| zip4j | The library Dapple uses to write zip files with an optional AES password. | [zip4j](https://github.com/srikanth-lingala/zip4j) |
