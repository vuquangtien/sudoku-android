# Sudoku Engine Guide (M02)

The `:sudoku-engine` module is Kotlin/JVM only. It has no dependency on Android, Compose, Activity, ViewModel, Room, or Android clocks. The Android app consumes it through the existing Gradle project dependency.

## Public models

- `CellIndex(row, column)` checks the 0–8 coordinate range and exposes `flatIndex` and `regionIndex`.
- `SudokuBoard` represents exactly 81 values. Zero is empty, and 1–9 are Sudoku digits. It copies input arrays, returns defensive value copies, and changes through `withValue` return a new board.
- `SudokuSolution.create(board)` only creates a solution from a full, locally valid board.
- `SudokuPuzzle.verify(givens, solutionBoard, difficulty, ...)` checks the solution, clues, uniqueness, and difficulty label before creating a puzzle. Puzzle givens and solution are immutable.
- `SudokuDifficulty` offers `EASY`, `MEDIUM`, and `HARD`. These labels are deterministic engine profiles, not human-calibrated ratings.

Board construction returns `BoardCreationResult` rather than allowing a malformed board. Constraint checks are intentionally separate: a correctly shaped board can still contain a duplicate or be locally valid while having no solution.

## Validation and gameplay operations

`SudokuValidator.validate` returns `Invalid`, `Incomplete`, or `Complete`. `findConflicts` identifies duplicate values by row, column, or 3×3 region and lists all cells involved. `candidates` returns the legal digits for an empty cell. `conflictsAt` supports later cell highlighting.

`SudokuGameplay.proposeMove` rejects attempts to change givens and returns an immutable proposed board for editable cells. Rule conflicts are reported independently of whether a value matches the known solution. Callers select `RULES_ONLY` or `ALSO_COMPARE_WITH_SOLUTION`; this lets an interface show Sudoku rule conflicts separately from an optional solution-checking hint. `hint` returns a value from the puzzle's unique solution. `checkCompletion` requires the current board to equal that solution and contain no conflicts.

The app's M03 `GameSession` wraps these immutable values with notes, bounded undo snapshots, timer data and counters. The engine remains unaware of navigation, Android lifecycle and persistence.

## Solver and bounded work

`SudokuSolver.solve` returns a typed `SolveResult`. `countSolutions(board, limit, maxSearchNodes, seed, cancellation)` returns a `SolutionCountResult` that distinguishes invalid input, exhausted search, reaching the solution cap, cancellation, and a search-budget limit. Use `limit = 2` to distinguish zero, one, and multiple solutions without counting beyond two.

Search uses bit masks for the digits already used in each row, column, and region. At every step Minimum Remaining Values (MRV) chooses the empty cell with the fewest legal digits. Backtracking tries each remaining candidate, restores its internal state on return, and never modifies the caller's immutable board. A supplied seed randomizes candidate order reproducibly; with no seed, search order is stable. The default cancellation signal observes thread interruption; callers can supply a cancellation predicate.

For a fixed 9×9 board, validation and candidate lookup do a small bounded amount of work (O(81) for full conflict validation, O(9) peer lookup for a candidate). Backtracking has exponential worst-case work in the number of empty cells. MRV reduces the practical search tree but does not change that worst-case bound. `maxSearchNodes` and cancellation keep search bounded from the caller's perspective.

## Generator and difficulty profile

`SudokuGenerator.generate(GenerationConfiguration, cancellation)` is seeded and bounded. It uses randomized solving to create a completed board, shuffles cells for clue removal, and accepts a removal only after a search capped at two solutions reports exactly one. It stops at the configured candidate-removal limit, attempt limit, search budget, or cancellation. Before returning success it performs another uniqueness check. Exhaustion returns a typed `GenerationResult.Failure`; it never returns a lower or mislabeled difficulty as success.

`DifficultyRater` first applies naked singles and hidden singles in rows, columns, and regions. A board solved by this profile is `EASY`. If the singles profile stalls on a solvable puzzle, deterministic MRV solution search supplies an effort proxy: up to and including 500 visited nodes is `MEDIUM`; more than 500 is `HARD`. The classification records logical steps, techniques, search nodes, empty-cell count, and whether guessing was required. Empty-cell count is descriptive and is not a scoring input.

These thresholds are engineering categories chosen to make generation reproducible. They have not been validated against players, teaching materials, or a broad curated benchmark. The 300-seed experiment in [`../reports/m02/generation-experiment.csv`](../reports/m02/generation-experiment.csv) checks consistency and bounded generation behavior on the specified corpus, not perceived human difficulty or Android-device speed.

## Seed reproducibility and integration

For the same engine version, seed, and configuration, generation and seeded solving are deterministic. The generator mixes the root seed with attempt and operation salts to avoid adjacent attempt seeds collapsing into the same stream. Reproducibility across future algorithm changes is not promised; persist the generated puzzle and solution for an active game instead of regenerating them after an update.

In M03, `GameViewModel` calls the injected `GamePuzzleGenerator` on `Dispatchers.Default`. Its `CancellationSignal` checks the requesting coroutine job; a replaced request is cancelled and its request ID is checked before accepting a result. The ViewModel owns the immutable `GameSession` and publishes `StateFlow<GameUiState>`. SudokuEngine supplies move validation, hints, conflicts and completion; Compose renders the ViewModel state and does not keep another board copy. A monotonic timer is owned by the ViewModel. `LifecycleEventEffect(ON_STOP)` pauses play except during Activity configuration changes. The current session is memory-only; Room persistence and process-death recovery are reserved for M04.

## Defense explanation (Tiếng Việt)

Engine dùng bảng bất biến 81 ô; số 0 là ô trống. Bộ kiểm tra rà hàng, cột và khối 3×3. Bộ giải chọn ô còn ít khả năng nhất (MRV), thử từng số bằng quay lui và dừng sớm khi đủ hai nghiệm để biết đề có duy nhất hay không. Bộ sinh xóa từng gợi ý, chỉ giữ lần xóa nếu bộ giải vẫn xác nhận đúng một nghiệm; số lần thử, số bước tìm kiếm và hủy tác vụ đều có giới hạn. Nhãn độ khó dựa trên kỹ thuật đơn giản và số nút tìm kiếm, chưa đại diện cho đánh giá của người chơi.
