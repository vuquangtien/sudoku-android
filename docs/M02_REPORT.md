# M02 Report — Sudoku Engine Implementation

**Status:** Implementation and requested build-side evidence complete. This report covers the pure Kotlin/JVM engine and does not claim that Android gameplay UI is complete.

## Executive summary

Implemented an immutable, Android-independent Sudoku model, validator, MRV backtracking solver, bounded seeded puzzle generator, difficulty proxy, and gameplay-facing move/hint/completion operations. The engine suite passed 48 tests; the existing app ViewModel suite passed 1 test. Debug APK packaging and lint also completed successfully. A fixed experiment attempted 300 generations (100 per level); all 300 succeeded, and independent audits found zero invalid, non-unique, difficulty-mismatched, or duplicate returned puzzles.

## Repository and environment

- Project and independent Git root: `/home/tien/sudoku-android`.
- No commits, pushes, emulator launch, or changes to parent-repository history were made.
- Runtime baseline retained: JDK 25, Gradle 9.7.0, AGP 9.3.1, Kotlin/Compose compiler 2.4.21, Compose BOM 2026.09.00, Android SDK API 37.0, Build Tools 36.0.0; Java and Kotlin bytecode target 17.
- No dependency version changes were needed for M02. Gradle remained configured for a 1536 MiB heap, at most two workers, and no parallel project execution.
- `adb devices -l` reported an empty attached-device list. The emulator was not started. Runtime launch and instrumentation execution remain unverified and are still due by M06 under the approved M01 exception.

## Implemented engine

See [`../sudoku-engine/ENGINE_GUIDE.md`](../sudoku-engine/ENGINE_GUIDE.md) for the public API and defense explanation.

- **Models:** checked `CellIndex`; immutable `SudokuBoard`; validated `SudokuSolution`; `SudokuPuzzle` with matching clues, unique solution, and difficulty-label verification; typed construction failures.
- **Validation:** row, column, and 3×3 region duplicates; conflict-cell identification; legal candidates; invalid/incomplete/complete distinction. Local validity is not treated as proof that a board has a solution.
- **Solver:** bit-mask constraint tracking, Minimum Remaining Values (MRV), backtracking, caller-board preservation, optional seeded ordering, cancellation and positive node budgets. Solution counting stops at a configurable positive limit; limit two is used for uniqueness.
- **Generator:** randomized solved-board creation, seeded clue-removal order, removal accepted only after limit-two uniqueness checking, independent final uniqueness check, bounded attempts/candidate checks/node budgets, cooperative cancellation, and typed failure. A failure is not relabeled as a successful puzzle.
- **Difficulty:** naked and hidden singles first; `EASY` if that profile finishes without search; for a solvable puzzle that requires search, at most 500 visited MRV nodes is `MEDIUM`, above 500 is `HARD`. Empty-cell count is recorded but does not set the label. These are deterministic engineering proxies, not human-calibrated difficulty.
- **Gameplay operations:** immutable move proposals; given-cell protection; optional rule-only or solution-comparison feedback; hints from the stored unique solution; completion requires equality with that solution and no rule conflicts.

No full UI gameplay, notes, undo stack, timer, persistence, or history was added in M02.

## Algorithms and limits

Sudoku constraints require each non-empty value to appear no more than once in each row, column, and 3×3 region. Solver masks make candidate checks small; MRV chooses the most constrained blank cell before recursing. Backtracking has exponential worst-case complexity in the number of blanks, so search limits and cancellation are part of the public API. Conflict validation is O(81) for this fixed board; candidate lookup examines at most 9 row, 9 column, and 9 region cells.

The generator caps attempts, removals per attempt, and search nodes. A fixed seed and identical configuration reproduce output for this algorithm version. Future algorithm changes may change generated puzzles; a live game should persist its puzzle and solution instead of regenerating them.

Difficulty thresholds have not been calibrated with human players or an instructor-provided corpus. The desktop experiment below does not establish Android-device performance.

## Automated tests

| Command | Result | Tests | Duration shown by Gradle |
|---|---:|---:|---:|
| `./gradlew :sudoku-engine:test --no-daemon --max-workers=2` | Exit 0 | 48 passed, 0 failed, 0 skipped | 14 s |
| `./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2` | Exit 0 | 1 passed, 0 failed, 0 skipped | 12 s |

Coverage includes malformed dimensions and values, duplicate constraints, candidates, defensive copies, unique/multiple/zero-solution cases, early stop at two, completion, seeded solver repeatability, generation repeatability and seed-stream variation, bounded difficulty failure, clue preservation, move conflicts versus solution mismatch, hints, and completion. The app regression is `togglePauseEmitsNewImmutableUiState`.

XML result evidence is in `sudoku-engine/build/test-results/test/` and `app/build/test-results/testDebugUnitTest/`. These generated result files are local build outputs and are not source deliverables.

## Generation experiment

Command:

```bash
./gradlew :sudoku-engine:generationExperiment --no-daemon --max-workers=2
```

The executable experiment used fixed seeds 0–99 for each difficulty, 32 attempts per seed, up to 81 candidate removals per attempt, at least 30 empty cells, and 100,000-node limits for generation, uniqueness, and rating searches. The runner independently checked clue/solution consistency, solution validity, solution count capped at two, and assessed difficulty. Failed attempts remain in the denominator. Duplicate puzzles were compared by the full 81-character givens board.

| Requested level | Attempted | Succeeded | Success rate | Invalid | Non-unique | Difficulty mismatch | Duplicate | Median ms | p95 ms | Maximum ms |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| EASY | 100 | 100 | 100% | 0 | 0 | 0 | 0 | 1.439 | 5.670 | 31.899 |
| MEDIUM | 100 | 100 | 100% | 0 | 0 | 0 | 0 | 4.987 | 23.297 | 36.050 |
| HARD | 100 | 100 | 100% | 0 | 0 | 0 | 0 | 17.267 | 58.479 | 95.593 |
| **Total** | **300** | **300** | **100%** | **0** | **0** | **0** | **0** | **4.859** | **45.101** | **95.593** |

All returned records were independently marked `VALID`, had solution count 1, and matched the requested profile. There were no failed attempts or failure reasons in this final fixed-seed corpus. Latencies are observed desktop JVM measurements only; they are not promises for Android phones. The maximum was one observed sample, not a worst-case bound.

Machine-readable evidence: [`../reports/m02/generation-experiment.csv`](../reports/m02/generation-experiment.csv), 300 data rows, SHA-256 `788f733c3332ad7c4b56591940926bdd6396e7b286861e67ef73b0ec7ae163ef`.

During development, an earlier seed derivation produced duplicate puzzles across different seed/attempt pairs. That diagnostic run is preserved in `reports/m02/generation-experiment-initial-seed-collision.csv` rather than hidden. The seed mixing was corrected and a regression test now checks distinct derived streams for the 600 seed/attempt pairs in the experiment range. Subsequent diagnostic runs and the final run had no duplicate boards. Earlier runs are retained as diagnostics; the table above and canonical CSV are the final result after the fix.

## Android build and static analysis

| Command | Result | Duration shown by Gradle |
|---|---:|---:|
| `./gradlew :app:assembleDebug --no-daemon --max-workers=2` | Exit 0; debug APK produced | 11 s |
| `./gradlew :app:lintDebug --no-daemon --max-workers=2` | Exit 0; 0 errors, 5 warnings | 21 s |

The five lint warnings are version-update suggestions for Gradle, AGP, Kotlin plugins, and Compose BOM. No lint errors were reported. The versions were kept because the existing frozen stack builds and the requested work did not demonstrate a compatibility blocker.

APK: `app/build/outputs/apk/debug/app-debug.apk`  
Size: 12,518,543 bytes  
SHA-256: `bf67d3e1618a679ac256fd858387b9a72e2d7c02e4f4155087d289fafaa1316c`  
`aapt dump badging` verified application ID `dev.tien.sudoku`, version `0.1.0`, min SDK 26, target SDK 37.

`adb devices -l` showed no devices. Connected instrumentation and launch/navigation runtime checks were **NOT RUN**. No screenshot is claimed.

## Files created or changed

- Engine implementation: `CellIndex.kt`, `model/SudokuBoard.kt`, `model/SudokuDifficulty.kt`, `model/SudokuPuzzle.kt`, `validation/BoardValidation.kt`, `validation/SudokuValidator.kt`, `solver/CancellationSignal.kt`, `solver/SudokuSolver.kt`, `rating/DifficultyRater.kt`, `generator/SudokuGenerator.kt`, `gameplay/SudokuGameplay.kt`.
- Engine tests and experiment: `BoardValidationTest.kt`, `SudokuFixtures.kt`, `SudokuSolverTest.kt`, `SudokuPuzzleTest.kt`, `SudokuGameplayTest.kt`, `DifficultyRaterTest.kt`, `SudokuGeneratorTest.kt`, `GenerationExperiment.kt`.
- Engine Gradle task: `sudoku-engine/build.gradle.kts`.
- Documentation: this report, `sudoku-engine/ENGINE_GUIDE.md`, `README.md`, and `docs/COURSE_TRACEABILITY.md`.
- Canonical experiment and preserved development diagnostics: `reports/m02/*.csv`.

M01 files and dependency versions were preserved. No Git commit was created.

## Known limits and remaining risks

- Difficulty labels describe this specific singles-plus-search profile; user-perceived difficulty is untested.
- A 100% result on 300 seeds is evidence for that fixed corpus, not a proof for all inputs or seeds.
- Search is exponential in the worst case; it is bounded by node limits and can be cancelled.
- Desktop timings are not Android performance measurements.
- `SudokuPuzzle.verify` performs uniqueness and difficulty checks; call it off the main thread for untrusted or expensive persisted data.
- UI game-session state, Room/DataStore persistence, history, timer, and full gameplay remain future work.
- M01 runtime launch and instrumentation verification remain outstanding and must be completed in M06 before final product acceptance.

## M03 integration proposal

Add a `GameSession` value in the app layer with the puzzle, current immutable board, notes, selected cell, undo snapshots, elapsed active time, and status. Let `GameViewModel` own the session and publish one `StateFlow<GameUiState>`. Dispatch generator and expensive solver calls on a background coroutine; bridge job cancellation to `CancellationSignal`; map typed engine results to state/events. Each move calls `SudokuGameplay.proposeMove`, while hints/completion use the stored puzzle solution. Compose should render the ViewModel state and send events rather than keep another mutable board. Persistence is not part of M02.

## Course explanation (Tiếng Việt)

M02 hoàn thành phần lõi luật Sudoku bằng Kotlin thuần, tách khỏi Android để chạy unit test nhanh và độc lập. Bộ giải dùng quay lui và MRV: luôn chọn ô có ít ứng viên nhất để giảm nhánh cần thử. Bộ sinh tạo bảng hoàn chỉnh, xóa gợi ý từng bước và chỉ giữ lại đề khi bộ đếm giới hạn ở hai nghiệm xác nhận đề có đúng một nghiệm. Việc phân loại EASY/MEDIUM/HARD dựa trên singles và số nút tìm kiếm của thuật toán, chưa được kiểm chứng với cảm nhận của người chơi. Android sẽ gọi engine trong coroutine nền ở M03; giao diện không tự giữ một bản bàn chơi thứ hai.

## Outstanding M01 runtime obligation

The Project Director accepted M01 build-side acceptance while temporarily waiving runtime evidence for lack of a device and host memory constraints. M02 does not close that exception. Run app launch, basic navigation, and connected instrumentation on an available device/emulator during M06 and retain actual evidence.
