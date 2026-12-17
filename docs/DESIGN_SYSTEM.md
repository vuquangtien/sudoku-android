# M10 Design System

## Visual identity

The game uses a quiet, focused visual identity: rounded surfaces, restrained accent color, clear numeral hierarchy and no borrowed commercial assets. Material 3 color roles are centralized in `ui/theme/Theme.kt`; spacing and component shapes use Compose Material defaults with local 8 dp-based spacing values. The board uses stronger lines every third cell and thinner interior separators.

### Persisted palettes

`VisualPalette` is stored as a DataStore enum name. Invalid or missing values fall back to `CLASSIC_LIGHT`.

| Choice | Behavior |
|---|---|
| Classic Light | Fixed light evergreen and paper palette |
| Classic Dark | Fixed dark evergreen palette |
| Ocean | Cyan/blue surfaces; follows System/Light/Dark mode |
| Forest | Green and muted gold; follows System/Light/Dark mode |
| Warm Paper | Warm parchment and amber; follows System/Light/Dark mode |
| High Contrast | Black/white surfaces and stronger outlines; follows System/Light/Dark mode |

The separate System/Light/Dark choice controls adaptive palettes. The two Classic choices explicitly select their own brightness. Selected cells use a distinct tertiary container, givens use bold text, player digits use the primary color, and conflicts include a textual marker and error color. Error feedback can be disabled without changing legality or completion checks.

## Motion

- Cell highlight changes animate through a short color transition.
- Number changes use a brief crossfade in a stable cell slot.
- Progress changes animate over 220 ms.
- Completed rows, columns and boxes receive a quiet surface tint only when all nine entries match the solution; a semantic event triggers a short completion cue.
- Navigation uses a 170 ms fade with a small horizontal offset.
- A bounded 18-particle victory effect lasts about one second. Its session key and saveable one-shot flag prevent replay during ordinary recomposition or rotation; restored result routes keep the static congratulatory state.
- Time Attack warnings change surface and text roles at 30 seconds; no continuously running pulse is used.
- Reduced Motion disables the optional transitions and particle movement.

Animations are state/event-driven and contain no unbounded loops. The 9×9 grid still composes 81 cells; current cell content remains derived from the immutable game session. Actual frame timing and visual behavior remain unverified on a physical device.

## Sound and haptics

The eight short mono WAV cues in `app/src/main/res/raw/` were generated locally as original sine-wave patterns. `GameplayFeedbackPlayer` loads them into one small `SoundPool` and releases the pool when the app composition leaves. Semantic events map to tap, correct, incorrect, note, hint, unit-complete, victory or failure cues. The settings defaults disable sound and vibration. Optional haptics use Compose's platform haptic feedback types and require no added permission. Actual acoustic quality, device routing, vibration strength and lifecycle behavior have not been device-tested.

## Accessibility and responsive behavior

- Sudoku cells expose row, column, value, clue/editable, selected, conflict and note semantics.
- Game action controls have content descriptions.
- Error state uses a `!` marker and semantic description in addition to color.
- Controls remain in a vertically scrollable screen on narrow devices; wide layouts place controls beside the board.
- Material typography scales with system font settings. Some board numerals intentionally use compact fixed sizing to preserve the 9×9 grid; larger-font usability still needs real-device review.
- Reduced Motion is persisted and applied to UI transitions. Sound and vibration have independent persisted toggles.

## Resource and performance limits

No animation, audio or particle dependency was added. The generated audio files total under 100 KB. SoundPool has at most three simultaneous streams. The celebration has a fixed 18 particles and a finite duration. There is no emulator or device runtime evidence in M10; APK assembly and static checks do not establish smoothness, contrast or accessibility on hardware.
