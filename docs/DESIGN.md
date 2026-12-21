# Brand and UI Specification — Dapple V1

## 1. Brand identity

**Name:** Dapple  
**Tagline:** Little moments, kept close.  
**Brand phrase:** Keep the little things.

Dapple is warm, sunny, gentle, playful and personal. It should feel like a beautiful, well-loved journal in a modern Android form: bright and inviting, but not childish or cluttered.

The two supplied reference boards are required visual references:
- `design-references/dapple-brand-board.png`
- `design-references/dapple-ui-system.png`

Use them to guide the logo, palette, illustration style, component character and atmosphere. They are mood and system references, not a requirement to copy every mockup or its sample text.

## 2. Logo and icon

The selected logo concept is **Dapple / sunlit pages**: a warm yellow sun form combined with coral, page-like shapes. It should suggest a small book or pages catching sunlight.

- Use the selected Dapple mark from the reference boards as the primary direction.
- The app icon uses the mark alone, centred in a soft rounded-square container.
- Wordmark uses an expressive editorial serif.
- The mark must remain legible at launcher-icon size.
- Do not substitute the unselected monogram or three-blob cluster concepts.
- Do not redraw the logo as a generic microphone: the brand mark represents memories/pages, while the microphone is an interaction icon.

## 3. Colour palette

Use the refined palette shown in the second supplied reference board as the current visual source of truth. The earlier board's palette is superseded where values differ.

| Token | Hex | Intended use |
|---|---|---|
| Vanilla | `#FFF6E8` | Main warm background |
| Paper | `#FFFBF3` | Elevated surfaces and cards |
| Butter | `#FFD978` | Sunny highlights and secondary emphasis |
| Peach | `#FFC9AE` | Soft surfaces and supporting accents |
| Coral | `#ED967E` | Primary recording/action accent |
| Apricot | `#F5AA80` | Supporting warm accent |
| Poppy | `#E97867` | Stronger coral/action state |
| Sage | `#B9D9B5` | Botanical secondary accent |
| Lilac | `#D9C8EF` | Occasional soft secondary accent |
| Cocoa | `#51413C` | Primary text and dark outlines |

Use colours intentionally. Do not make every card a different pastel. Vanilla/Paper should dominate; Coral/Poppy should make primary actions unmistakable; Butter should provide sunshine accents; Sage and Lilac should be occasional supporting colours. Ensure text contrast and accessible states.

## 4. Typography

The reference direction specifies:
- **Display/headings:** Recoleta or Lora.
- **UI/body:** Nunito or Quicksand.
- **Metadata/timestamps:** IBM Plex Mono.

Use available, properly licensed font files. If the exact named font cannot be bundled, choose the closest available alternative in the same role and document the substitution. Do not silently use an unrelated default font.

Typography should be expressive in headings but highly readable in transcripts and controls. Use tabular numerals for timers and durations.

## 5. Visual language

- Bright, warm and sunlit rather than muted or corporate.
- Soft organic shapes, botanical details and occasional small illustrations.
- Rounded surfaces with restrained depth and subtle tonal separation.
- Friendly line icons with consistent stroke weight.
- Warm, tactile visual atmosphere; avoid heavy textures that reduce legibility.
- Strong hierarchy and generous breathing room.
- Use decorative illustrations selectively, especially for empty states and brand moments.
- Avoid generic dashboard grids, excessive cards, noisy gradients, neon colours, purple-dominant palettes and unnecessary explanatory copy.

The UI should be minimal even when the brand artwork is expressive.

## 6. Core component direction

### Recording control
- Large, prominent circular or softly rounded control.
- Coral/Poppy primary treatment.
- Clear idle, recording, paused and stopping states.
- Real waveform derived from microphone input, not a decorative random animation.
- Large elapsed timer.
- Haptic feedback on start and stop.
- Accessible labels and touch targets.

### Entry row/card
- Clear title and local timestamp.
- Duration and small playback affordance.
- Optional small visual thumbnail/illustration only where it adds value.
- Compact transcript preview.
- Overflow menu for secondary actions.
- Avoid making every entry visually heavy.

### Audio player
- Clear play/pause action.
- Waveform or progress track.
- Current position/duration.
- Seek interaction with accessible controls.

### Empty states
Use warm, concise language and restrained illustrations. Examples of intent:
- No memories: encourage the first recording without pressure.
- Transcribing: explain that the voice is being turned into text.
- No search results: suggest changing the search/date, without blame.

## 7. Motion and interaction

- Recording button transitions should communicate state clearly.
- Waveform responds to actual audio input.
- Use subtle fades and short movement for navigation and entry appearance.
- Avoid long, decorative animations that delay actions.
- Respect Android reduced-motion/accessibility preferences.
- Haptics are purposeful, not constant.
- Preserve one-handed usability and generous touch targets.

## 8. Themes and accessibility

- Light theme is the default and follows the warm palette.
- Dark theme must be separately art-directed using warm dark surfaces and readable warm text; do not simply invert colours.
- Support system theme selection.
- Maintain accessible contrast, scalable text, content descriptions and screen-reader semantics.
- Do not communicate recording/transcription state by colour alone.
- Respect font scaling and reduced-motion settings.

## 9. Reference-board interpretation

The first reference board establishes:
- Dapple wordmark and sunlit-pages logo concept.
- “Keep the little things.” as a brand essence phrase.
- Warm palette and serif/sans/mono typography roles.
- Android home concept, icon, archive metaphor and recording/player component direction.

The second reference board establishes:
- “Little moments, kept close.” as the primary tagline.
- Refined palette values, including Poppy, Sage and Cocoa.
- Logo/icon variants and the selected warm editorial illustration atmosphere.
- Recording button states, waveform, audio player and empty-state illustration direction.

Where the boards show illustrative personal names, dates or sample entry content, treat those as mock content only. Do not hard-code them into the product.
