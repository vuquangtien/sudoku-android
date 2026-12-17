# Sudoku Puzzle Game — UX Design and M03 Implementation

**Status:** This began as an M00 proposal. M03 now implements Home, Difficulty Selection, Game, and Game Result in Compose/Material 3. Statistics and Settings remain clearly labelled placeholders. Device appearance, responsive behavior and TalkBack still require M06 runtime review.

## 1. Design principles

- Keep the 9×9 board the visual focus; group secondary actions and avoid clutter.
- Show the same selected-cell and conflict meaning in light and dark themes.
- Use both color and shape/text cues for selection, conflict, givens, and player entries.
- Provide predictable back behavior, clear confirmation before losing a session, and direct recovery after interruption.
- Scale layouts to available width/height. On compact phones, prioritize board and number pad; on expanded widths, use a two-pane arrangement.

## 2. Screen inventory

| Screen | Layout and components | Main states/interactions |
|---|---|---|
| **Home** | Product identity, Continue card when an in-memory session exists, prominent New Game, Statistics and Settings destinations. | Continue resumes the same paused session. A new puzzle does not discard an unfinished one without confirmation. |
| **Difficulty Selection** | Easy/Medium/Hard cards with descriptions of the engine profile. | Selection starts bounded generation. If a session is unfinished, a dialog confirms replacement. Generation displays progress and can be cancelled; a typed failure offers Retry. |
| **Game** | Top navigation/pause/restart actions, elapsed timer, difficulty and mistake count; square 9×9 board; Notes/Undo/Erase/Hint controls; 1–9 pad. | Generating, playing, paused dialog, selection/highlights, clue/entry, note mode, rule conflict, solution mismatch, completion. |
| **Game Result** | Completion message, difficulty, active time, mistakes/hints, Play Again and Home. | Current session summary only. No saved-history claim; persistence is reserved for a later milestone. |
| **Statistics/History** | Destination retained. | Explicit unavailable state until local history is implemented. |
| **Settings** | Destination retained; theme follows the Android system. | Explicit unavailable state until settings persistence is implemented. |

## 3. Game screen and board interaction

- Keep the board square and centered, with thin separators inside boxes and stronger separators between 3×3 regions. Add row/column coordinates to accessibility semantics rather than visual clutter by default.
- Give clues a stronger weight and distinct text style; player entries use a separate style. Use an underline, icon, or explicit spoken “conflict” label alongside a conflict color.
- For a selected cell, show a clear outline. Tint the same row, column, and box subtly; mark equal digits with another shape/weight so the selected cell remains distinguishable.
- Tapping a cell selects it. Tapping a digit enters/replaces its value unless Notes mode is active; in Notes mode the digit toggles as a candidate. Tapping the selected digit again may clear it only if that interaction is made explicit and tested; default behavior should be predictable.
- Number pad uses a 3×3 arrangement for digits 1–9 with consistent labels and disabled state when no editable cell is selected. Erase, undo, and hint are separate labelled actions.
- Givens remain selectable for highlighting but digit entry/erase is disabled. Explain this through disabled control semantics or concise feedback, not a silent no-op.
- Conflicts identify all affected cells in the same row, column, or box. Optional solution-check/mistake assistance is separately switchable; ordinary rule conflicts remain visible.
- When all cells match the solution, transition once to Game Result; prevent duplicate history entries on recomposition/process recreation.

### Implemented input and undo policies (M03)

- Notes are free pencil marks from 1–9, stored per empty editable cell. They are not filtered to legal candidates and are not removed from peer cells when a value is entered.
- Entering a final value clears notes in that cell. A hint also clears notes in its target cell. Undo restores that action's board and note state.
- Erase in Value mode clears the selected value and cell notes. Erase in Notes mode clears notes only. Empty erase actions create no history entry.
- Undo stores at most 100 board/note/selection/input-mode snapshots. Undo does not rewind elapsed time, mistake total or hint total.
- A mistake is counted once when a user changes a cell to a value that differs from the stored solution. Re-entering the same value and selecting cells do not increase it. A correct later entry or undo does not decrease this historical count. There is no game-over threshold.
- Hint uses the selected cell if it is empty or wrong; otherwise it chooses the next eligible cell. A hint is undoable while the game remains active, and increments the historical hint total. If it completes the puzzle, the completed game locks immediately.
- Returning Home pauses the game and retains it only in the current app process. Process-death restoration and persistent history are not implemented in M03.

## 4. Navigation flows

```mermaid
flowchart TD
  H[Home] -->|New game| D[Difficulty selection]
  H -->|Continue| G[Game, restored paused]
  D -->|Choose level| G
  G -->|Complete| R[Game result]
  R -->|Home / Play again| H
  H --> S[Statistics and history]
  H --> P[Settings]
  G -->|Back / leave| H
```

Back from Game pauses and retains the session in memory. If a new game would replace an unfinished one, offer Keep my puzzle or Replace and start. A paused game remains resumable from Home. Game Result is a terminal summary; the ViewModel emits its navigation effect once on the transition to Completed.

## 5. UI state model

The Game ViewModel emits one immutable state, including board cell values/given/notes/conflict flags; selection and related-cell highlights; Notes mode; enabled actions; timer text and pause state; generation/loading state; and user-visible errors/results. Compose derives colors, shapes, content descriptions, and enabled states from that model. UI must not independently store authoritative cell values.

## 6. Theme, adaptive layout, and accessibility

- Material 3 color schemes follow system theme by default, with explicit Light/Dark overrides. Check board contrast separately from default Material surfaces.
- Compact phones: board uses available width above the number pad; vertical scrolling handles short height. Wider layouts place the board beside the action/number controls. This layout is implemented but has not been visually exercised on device.
- Text scaling: keep labels/actions readable and prevent controls from being clipped; the board digits may cap scaling only if an alternate accessible path remains available.
- Each cell semantic label includes row/column, current value or empty, given/editable, selected, notes, and conflict status. Avoid announcing 81 cells noisily on every timer tick; keep timer semantics separate.
- Number-pad digits and actions have descriptive labels, roles and enabled states. Cell labels include row, column, value, given/editable, selected, conflict/mismatch and notes. Directional grid navigation and TalkBack traversal still need usability review.
- Do not rely only on color: use outline/shape and spoken/text conflict labels; test color contrast in both themes.
- A 9×9 grid cannot provide 48dp-wide cells on every narrow phone while also fitting edge-to-edge. Validate actual touch usability and TalkBack navigation on compact devices; document any constrained targets and prioritize a cell traversal/accessibility action path.

## 7. UX acceptance checks

- First-time player can start a game without instructions and identify the selected cell, digit entry, erase, notes, pause, and hint actions.
- Givens and player entries are visually distinct in light/dark themes and remain legible with text scaling.
- Conflicts can be understood without distinguishing colors; disabled actions have an explanation.
- Home clearly distinguishes Continue from New Game; replacing an active game cannot happen accidentally.
- Compact and expanded layouts should keep the board square and controls reachable; this acceptance check is not verified until M06 device review. TalkBack semantics are implemented but not yet exercised with the service.
