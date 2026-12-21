<div align="center">

# Design

The brand, the colours, the type and how the screens behave.

</div>

## Brand

Dapple is warm, sunny and personal, like a well-loved paper journal. Two reference boards in [`design-references/`](../design-references) set the direction: [`dapple-brand-board.png`](../design-references/dapple-brand-board.png) and [`dapple-ui-system.png`](../design-references/dapple-ui-system.png). The app follows them closely: the mark, the palette, the illustrations, the empty states, the record controls, the waveform and the player.

The brand phrase is "Keep the little things." The tagline is "Little moments, kept close."

## Logo

The mark is a yellow sun behind three coral pages, like a book opening in sunlight. It stands for memories, not for a microphone. The microphone is only a control.

The artwork comes from [`design-references/images.png`](../design-references/images.png), a sheet with the mark, the mark with the wordmark, and three illustrations. The brand assets are cut from it:

- [`assets/brand/dapple-mark.svg`](../assets/brand/dapple-mark.svg) is a vector trace with gradients, used for the monochrome and notification icons.
- [`assets/brand/dapple-mark.png`](../assets/brand/dapple-mark.png) is the original artwork, used for the launcher icon.
- [`assets/brand/dapple-lockup.png`](../assets/brand/dapple-lockup.png) is the mark with the "Dapple" wordmark and its yellow stroke, used on the lock screen. A second copy with a cream wordmark is used in dark mode.

## Colour

| Name | Hex | Use |
|---|---|---|
| Vanilla | `#FFF6E8` | Background |
| Paper | `#FFFBF3` | Cards and raised controls |
| Butter | `#FFD978` | Sunlit highlights, selected tab |
| Peach | `#FFC9AE` | Soft fills and the halo around the record button |
| Coral | `#ED967E` | Waveform |
| Apricot | `#F5AA80` | Supporting warm accent |
| Poppy | `#E97867` | Accents that are not controls |
| Sage | `#B9D9B5` | Occasional green |
| Lilac | `#D9C8EF` | Occasional soft accent |
| Cocoa | `#51413C` | Text |

Two additions of our own. **Coral Ink** `#A8472F` is the accent for text and buttons on Vanilla, because Coral on Vanilla reaches only 2.2 to 1. **Cocoa Soft** `#6B5B55` is for secondary text.

The controls on the board are a stronger orange than the Poppy swatch, so the app samples them: **Flame** `#F57D51` for the record disc and play buttons, **Flame Deep** `#E96D47` for glyphs on cream controls, and a cream control face `#FBE7CF`.

Decided: glyphs on the orange record and play buttons are white, as on the board. White on Flame reaches about 2.6 to 1, below the 3 to 1 target for icons, so every control also has a text label for screen readers and a distinct shape for each state.

## Type

| Role | Font |
|---|---|
| Headings, titles, empty states | Lora (italic for titles in empty states and for "Tap to record") |
| Interface and transcripts | Nunito |
| Times, durations, the timer | IBM Plex Mono |

All three are open-licence fonts bundled in the app. Licences are in [`third_party/fonts`](../third_party/fonts).

## Layout

The idea comes from the name: a dapple is a patch of sunlight through leaves. Each screen is tinted from the top with the colour of the current hour, fading into Vanilla. Nothing is drawn on top of text.

- **Ground.** A tint from the top edge in the colour of the current hour, fading out by 45% of the height. A memory's own screen uses the hour it was recorded. In dark mode the base is warm brown and the tint is dimmer.
- **Day arc.** Home shows today as a sun path. The dotted arc runs midnight to midnight with 6, 12 and 18 marked. The sun sits at the current time, and each memory from today is a spot of light at the hour it was recorded. Tapping a spot opens that memory. The record button sits under the arc, in the same card.
- **Hour colours.** A memory takes its colour from the hour: dawn (Peach to Butter), day (Butter to Apricot), dusk (Apricot to Poppy), night (Lilac). The play button on every row is that orb.
- **Headers.** Every top-level screen has a Lora title with the yellow brush stroke from the wordmark under it. Home swaps the title for the mark and an italic greeting.
- **Cards.** Paper surfaces with a 1 dp hairline and a soft shadow, 24 dp corners for rows and 28 to 36 dp for large cards. Settings groups its options into one card per topic under an italic title.
- **Days.** In Memories each day starts with an italic title and a dotted rule.
- **Navigation.** A floating rounded bar above the bottom edge. The current place is a butter pill that carries its name; the others show icon and name in soft Cocoa.

## Controls

- **Record button.** An orange disc (Flame to Flame Deep) with a white ring and a white microphone. While recording, a thin peach ring and the white waveform glyph. The white glyph on the disc reaches about 3.1 to 1, enough for a symbol. The ring pulses while recording, unless the phone asks for reduced motion.
- **Raised buttons.** Pause and stop sit either side of the recording disc as cream circles with a soft shadow and an orange glyph; stop is a rounded square. Discard is the same button in the top corner.
- **Waveform.** Rounded bars from the real microphone level, faded toward the edges.
- **Player.** A cream pill with an orange play button, bars drawn from the recording, a thin progress line with a knob, and the time. Tapping or dragging the bars seeks.
- **List rows.** A small orange play button, the title, the time and length in mono, and a preview.

## Empty states

Three illustrations from the same sheet: an open book for "No memories yet." and an empty Trash, a sleeping cat while words are being made and after saving, and photographs for "Nothing here." on a search with no results. Titles are in italic Lora, centred. The edges of each cut-out were cleaned so they sit on both the light and the dark background.

## Motion and touch

Motion is short and never delays an action. Recording gives a light vibration on start and stop. Targets are at least 48 dp. Reduced motion stops the pulse.

## Themes and access

Light is the default. Dark is separately designed with warm dark surfaces and the same accents. System, Light and Dark are chosen in Settings. State is never shown by colour alone. Text scales with the phone's font size.
