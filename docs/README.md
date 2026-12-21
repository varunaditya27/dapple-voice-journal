# Dapple — Project Ground Truth

**Product:** Dapple  
**Tagline:** Little moments, kept close.  
**Brand phrase:** Keep the little things.  
**Specification:** V1.0  
**Status:** V1 scope frozen  
**Platform:** Android, offline-first  
**Primary capture language:** English

Dapple is a personal, voice-first journal and memory archive. It makes it effortless to capture thoughts throughout the day, preserves the original audio and timestamps, and keeps the resulting archive portable for future tools such as NovaAI.

## Read these documents in order

1. [`PRODUCT.md`](PRODUCT.md) — product purpose, screens, user flows and functional requirements.
2. [`DESIGN.md`](DESIGN.md) — brand identity, visual system, interaction and accessibility requirements.
3. [`ENGINEERING.md`](ENGINEERING.md) — Android architecture, storage, transcription, privacy, export and acceptance criteria.

The two files in `design-references/` are the supplied visual references. They are authoritative for the intended visual direction and should be consulted alongside `DESIGN.md`.

## Source-of-truth rules

- These documents define the V1 product. Do not invent additional features or expand scope without an explicit decision.
- The supplied reference images define visual direction, not pixel-perfect implementation requirements. Build a coherent, usable Android interface rather than reproducing the presentation boards literally.
- Where the reference boards differ, use the explicit decisions in `DESIGN.md`.
- Preserve the separation between original captured data, user edits and any derived metadata.
- Do not introduce network access, cloud services, analytics, accounts, remote APIs or AI chat functionality in V1.
- Do not silently discard, rewrite or overwrite original audio or original transcription.
- If a platform restriction makes a requirement impossible in a particular lifecycle state, implement the closest compliant behaviour and document the limitation. Never bypass Android privacy or foreground-service restrictions.

## Explicitly not part of V1

Cloud sync, accounts, social features, streaks, mood analysis, location capture, semantic/vector search, AI chat, AI life summaries, multi-device sync and external integrations.

## Definition of the product

Dapple should feel simple during everyday use and be dependable underneath. The ordinary user journey is: open or quick-launch, tap to record, speak, tap to stop, and continue with the day. Dapple saves the audio immediately and transcribes locally in the background. The archive remains useful even if transcription fails.
