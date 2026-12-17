# Course Alignment and Traceability (M10)

**Evidence source:** Course lesson descriptions below come from the Project Director's independent review. The implementation team has not personally inspected the original slide files. Lesson 0 mentions “Midterm project (maybe)”; no formal rubric or deadline has been confirmed. Internal targets are not lecturer requirements.

| Director-verified course content | Application | Evidence and limits |
|---|---|---|
| Lesson 0 — Assessment mentions “Midterm project (maybe)” without a formal project rubric | Keep project goals and difficulty labels provisional. | This project specification is an internal proposal, not an official rubric. |
| Lessons 1–3 — Kotlin basics, functions, classes and objects | Immutable board/session data, classes, sealed result types, enums, functions, extension helpers, repositories and ViewModels. | M09 adds pure Kotlin hint deductions and bounded undo/redo state; final totals are in M09_REPORT. |
| Lesson 4 — Android structure, Compose, activities, Gradle and accessibility | Native Activity, Gradle multi-module project, Material 3 screens, semantic labels and an original vector launcher icon. | APK assembles; actual rendering, launch and accessibility remain unverified without a device. |
| Lesson 5 — UI interaction, state, recomposition and automated tests | Composables render immutable StateFlow data and send events; preference, history and statistics flows update UI state. | M09 JVM tests cover redo, notes and hint behavior; Android instrumentation compiles but cannot run without a device. |
| Lesson 6 — Lists, grid, Material Design, theming, animation and accessibility | Interactive Sudoku grid, responsive game layout, six persisted color palettes, state-driven cell/progress/navigation transitions, bounded victory celebration, accessible controls and LazyColumn history. | Implemented and host-compiled; visual quality, animation smoothness, contrast, large fonts and TalkBack require real-device review. |
| Lesson 7 — Lifecycle, ViewModel, state, navigation, adaptive UI and architecture | GameViewModel owns the live session; Navigation Compose connects Home, Difficulty, Game, Result, History, Statistics, Settings and Help with optional route transitions; typed gameplay events drive one-shot effects. | Host implementation compiles; process-death restoration, device navigation and effect lifecycle remain unverified. |
| Lesson 8 — Coroutines, REST APIs, Retrofit and Coil | Coroutines run puzzle generation, saved-puzzle validation and database work off the UI thread. No REST/Retrofit/Coil integration is used because the game is fully offline and these services add no current player value. | No INTERNET permission or backend. |
| Lesson 9 — Flow, Room and DataStore | Room v3 stores active sessions, undo and redo snapshots, terminal history and score provenance; SQL provides history filtering and aggregates; DataStore stores theme palette, feedback, motion, highlights, candidates and note cleanup. | Migration and storage scenarios compile; actual database and file behavior remain unverified on device. |

## Internal product requirement traceability

IDs below belong to the proposed project specification, not a lecturer-issued rubric.

| Requirement | Current implementation | Evidence status |
|---|---|---|
| FR-08 — Continue a saved game | Home shows actual paused session metadata; restore validates and opens saved game paused. | Mapper/ViewModel tests pass; process-kill runtime check remains M06. |
| FR-13 — History | Room-backed chronological list, difficulty filter, date, duration, mistakes, hints, empty/loading/error/retry states. | ViewModel tests pass; Room ordering/query scenario is compiled, not run. |
| FR-14 — Statistics | Reactive Room SQL counts, per-level counts, best/average times, total active time, average mistakes and hints. | Unit state tests pass; Room aggregate fixture assertions compile, not run. |
| FR-15 — Settings | DataStore persists theme, error feedback, related/matching highlights, automatic candidates and note cleanup. | JVM build passed; actual DataStore reopen scenario compiles, not run. |
| FR-16 — Accessibility/adaptive UI | Cell semantics, labels for game actions, responsive wide/compact arrangement, scrollable support screens. | Source/test APK compile; device, TalkBack and large-text verification remain open. |

## Course-alignment decisions

- Lesson 8's networking topics are acknowledged but intentionally not used. Sudoku generation, play, history and preferences work offline; no online feature is established as mandatory.
- Coroutines are applied to cancellation-aware generation, repository operations and observable data. Room/DataStore concepts have direct product value.
- Sudoku difficulty labels are solver-profile proxies. They have not been calibrated through a human study.
- The pure Kotlin/JVM engine remains separate from Android, Compose and Room.

## Tiếng Việt — Giải thích để bảo vệ

Compose chỉ hiển thị StateFlow và gửi sự kiện; GameViewModel giữ trạng thái bàn chơi. Room lưu kết quả thật, truy vấn lịch sử mới nhất trước và dùng SQL để tính số ván, thời gian tốt nhất/trung bình và tổng thời gian. DataStore lưu giao diện cùng các lựa chọn highlight; các tuỳ chọn này chỉ thay đổi cách hiển thị, không thay đổi luật hay điều kiện thắng. LazyColumn hiển thị lịch sử theo khoá session ổn định. Coroutine giúp việc tạo đề và truy cập dữ liệu không chặn giao diện. Lesson 8 có dạy REST/Retrofit nhưng Sudoku offline không cần dịch vụ trực tuyến; vì vậy không thêm mạng chỉ để dùng thêm công nghệ. Nội dung môn học trên do Project Director xác minh độc lập, không phải nhóm đã tự đọc slide.

## M06 implementation-to-source mapping

| Course concept | Concrete project evidence | M06 status |
|---|---|---|
| Kotlin fundamentals, functions, classes and objects | `sudoku-engine/src/main/kotlin/dev/tien/sudoku/engine/`; `app/src/main/java/dev/tien/sudoku/game/GameSession.kt`; repositories and ViewModels below | Implemented; engine and app JVM suites pass. |
| Compose, state and recomposition | `app/src/main/java/dev/tien/sudoku/ui/screens/`; `app/src/main/java/dev/tien/sudoku/ui/Navigation.kt` | Source compiled into current APK; actual rendering not inspected. |
| Material Design and theming | `app/src/main/java/dev/tien/sudoku/ui/theme/`; `app/src/main/java/dev/tien/sudoku/ui/screens/SettingsScreen.kt` | Implemented and built; on-device theme persistence is unverified. |
| Lists and grids | `HistoryScreen.kt` uses a lazy list; `GameScreen.kt` renders the 9×9 board | Implemented; ergonomic layout remains unverified on real displays. |
| Navigation | `app/src/main/java/dev/tien/sudoku/ui/Navigation.kt` | Implemented and instrumentation APK compiles; connected navigation tests not executed. |
| Lifecycle, ViewModel, StateFlow and coroutines | `app/src/main/java/dev/tien/sudoku/ui/viewmodel/GameViewModel.kt` | Implemented; M06 adds a bounded persistence queue and order barrier. Device lifecycle behavior remains unverified. |
| Repository and Room/SQL | `app/src/main/java/dev/tien/sudoku/data/GameRepository.kt`; `app/src/main/java/dev/tien/sudoku/data/room/` | M09 schema v3 and migrations compile; DAO scenarios are not connected-run. |
| Preferences DataStore | `app/src/main/java/dev/tien/sudoku/data/settings/SettingsRepository.kt` | Candidate/note preferences added; integration scenario compiles, on-disk restart behavior remains unverified. |
| Accessibility | Semantics and labels in `app/src/main/java/dev/tien/sudoku/ui/screens/` | Present in source; TalkBack behavior was not tested. |

REST APIs, Retrofit and Coil are intentionally unused: all current gameplay and local data features are offline-first and do not need network services. This is an engineering choice, not an asserted lecturer requirement. The M06 course-to-source mapping is internal project traceability; the course-content descriptions remain based on the Project Director's review, not personal slide inspection.

## M08 — Game modes and mode-aware persistence

| Concept | Implementation | Evidence and limit |
|---|---|---|
| Kotlin functions, classes, enums and immutable data | Shared mode configuration and explicit session transitions | `game/GameMode.kt`, `game/GameSession.kt`; one session model serves six modes. |
| Compose, state and recomposition | Mode cards, difficulty choices, configurable time/mistake limits and mode-aware game/result rendering | `ui/screens/ModeSelectionScreen.kt`, `GameScreen.kt`, `GameResultScreen.kt`; device layout remains unverified. |
| Navigation | Home → Modes → Game → Result; unfinished replacement still requires confirmation | `ui/Navigation.kt`; source/build verified, connected navigation not run. |
| ViewModel, StateFlow and UDF | `StartMode` event applies validated configuration; terminal failure/completion is persisted once | `ui/viewmodel/GameViewModel.kt`; GameSession remains the single live board source. |
| Coroutines and cancellation | Background generation uses the engine's cancellation signal; a cancelled generation has no session/result record | `game/GameGeneration.kt`, `GameViewModel.kt`; mobile responsiveness is unmeasured. |
| Repository, Room, SQL and migration | Room v3 persists mode configuration, score provenance and redo; v1 rows become Classic | `data/room/SudokuDatabase.kt`, `Entities.kt`, `Daos.kt`, `RoomGameRepository.kt`, `EntityMapper.kt`; migration/storage tests compile but are not connected-run. |
| Automated tests | Daily seed, session transitions, score, ViewModel mode flow, mapper and Room migration coverage | `app/src/test/...` and `app/src/androidTest/...`; instrumentation awaits device. |

Scoring is a documented internal rule, not a lecturer requirement. M08 does not add REST, Retrofit, Coil, accounts or online challenges.

## M09 — Advanced gameplay and Room migration

| Feature / course concept | Source mapping | Verification boundary |
|---|---|---|
| Bounded Undo/Redo and immutable state | `app/src/main/java/dev/tien/sudoku/game/GameSession.kt`, `GameSessionSnapshot.kt` | Each stack is limited to 100 board/note/selection/input-mode snapshots; branch clearing, persistence round-trip and non-rewinding counters are covered by JVM tests. |
| Naked Single, Hidden Single, Naked Pair | `sudoku-engine/src/main/kotlin/dev/tien/sudoku/engine/gameplay/LogicalHintAdvisor.kt` | Pure deduction rules identify cells and explain why. Engine tests check solution consistency and conflict rejection; visual highlighting of every involved cell is not yet device-reviewed. |
| Smart notes and feedback counters | `GameSession.kt`, `GameScreen.kt`, `SettingsRepository.kt` | Candidates derive from engine validation; cleanup is configurable; progress and remaining digits derive from current session state. |
| Personal best comparison | `data/PersonalBest.kt`, `ui/Navigation.kt`, `ui/screens/GameResultScreen.kt` | Compares only prior completed history with same mode/difficulty, excludes current session and failed records; helper has JVM tests. |
| ViewModel UDF feedback events | `ui/viewmodel/GameViewModel.kt`, `ui/Navigation.kt`, `ui/GameplayFeedbackPlayer.kt` | Semantic gameplay effects are collected once and drive optional M10 sound and haptic feedback. Hardware behavior remains unverified. |
| Room migration v2→v3 | `data/room/SudokuDatabase.kt`, `Entities.kt`, `EntityMapper.kt`, `app/schemas/.../3.json` | Migration preserves active/history rows, adds redo and score-provenance flag; v1→v3 and direct v2→v3 instrumentation scenarios compile but have NOT RUN on device. |

For legacy scoring, a stored value of zero is not enough to know whether a score was actually calculated. `scoreCalculated` defaults false for migrated rows; newly recorded results set it true. UI therefore presents legacy score as unavailable, without inventing historical scoring.

## M09 — Giải thích tiếng Việt

Undo/Redo chỉ khôi phục bàn, ghi chú, ô chọn và chế độ nhập; thời gian, số lỗi và số lần dùng gợi ý là dữ liệu lịch sử nên không bị hoàn lại. Sau khi quay lại bằng Undo rồi tạo nước mới, nhánh Redo bị xoá. Bộ gợi ý logic nằm trong module Kotlin thuần, độc lập Android: Naked Single và Hidden Single có thể điền ô khi suy luận xác định được chữ số; Naked Pair giải thích việc loại ứng viên và không tự ý sửa bàn. Nếu người chơi đã nhập đáp án sai, ứng dụng dùng gợi ý theo lời giải và ghi nhãn rõ ràng. Room v3 bổ sung trạng thái Redo; migration giữ dữ liệu cũ, đồng thời đánh dấu điểm lịch sử là chưa được tính nếu không thể phân biệt số 0 cũ với điểm thật.

## M10 — Design, motion and game feel

| Course concept | Source mapping | Evidence boundary |
|---|---|---|
| Material 3, palette/theming | `ui/theme/Theme.kt`, `data/settings/SettingsRepository.kt`, `ui/screens/SettingsScreen.kt` | Six palettes and adaptive System/Light/Dark settings are implemented; storage instrumentation compiles but was not run. |
| Compose animation and recomposition | `ui/screens/GameScreen.kt`, `GameResultScreen.kt`, `ui/Navigation.kt` | Cell color/value, progress, route and finite celebration transitions are host-compiled. Device smoothness is unverified. |
| Gameplay events and one-way effects | `ui/viewmodel/GameViewModel.kt`, `ui/GameplayFeedbackPlayer.kt`, `ui/Navigation.kt` | Cell, value, note, hint, unit and terminal events map to optional short synthesized cues/haptics; cue mapping has a JVM test. |
| Accessibility and reduced motion | `ui/screens/GameScreen.kt`, `SettingsScreen.kt`, `ui/theme/Theme.kt` | Semantics and setting behavior exist in code; TalkBack, touch reach, font scaling and contrast need device inspection. |

No Compose, audio or haptics dependency was added. Sound files are locally synthesized original tones under `app/src/main/res/raw/`. Themes and accessibility semantics are M10 implementation claims; screenshots and actual hardware behavior remain unverified. REST/Retrofit/Coil remain intentionally unused for the offline product.

## M10 — Giải thích tiếng Việt

Giao diện dùng Material 3 với sáu bảng màu có thể lưu trên máy. Các màu trạng thái, chuyển động và âm thanh chỉ là phản hồi; luật Sudoku và nguồn trạng thái vẫn do GameViewModel cùng GameSession quyết định. ViewModel phát sự kiện một lần khi có thao tác; giao diện ánh xạ sự kiện sang tone ngắn hoặc rung nếu người dùng bật. Reduced Motion tắt chuyển cảnh và hiệu ứng hạt. Các kiểm tra hiện tại chứng minh mã biên dịch và logic ánh xạ event, chưa chứng minh hình ảnh, độ mượt hay rung/âm thanh thực tế trên thiết bị.

## M11 — Progression, achievements and replayability

| Course concept | Source mapping | Applied concept and verification boundary |
|---|---|---|
| Lessons 1–3 — Kotlin, functions, classes and objects | `app/src/main/java/dev/tien/sudoku/data/progression/ProgressionRules.kt`, `ProgressionRepository.kt`, `game/TrainingTutorial.kt` | Pure functions define XP, levels, streaks, achievements and guided objectives; no Android dependency in rule calculations. JVM tests cover thresholds, reward values, streak boundaries, achievement evidence and tutorial objectives. |
| Lessons 4–5 — Compose, state, recomposition and tests | `ui/screens/ProgressionScreen.kt`, `TrainingTutorialScreen.kt`, `StatisticsScreen.kt`, `ui/viewmodel/InsightsViewModels.kt` | Compose presents immutable ViewModel state, tutorial clicks update local presentation state and saved checkpoints only advance after Room confirms a write. Unit and instrumentation sources are compiled separately; real screen interaction is not verified without a device. |
| Lesson 6 — Material Design, lists, animation and accessibility | `ProgressionScreen.kt`, `StatisticsScreen.kt`, `HistoryScreen.kt` | Material 3 profile cards, achievement LazyColumn, UTC calendar, activity bars and filtered/sorted history; semantics label calendar days and achievement progress. Visual contrast, large font and TalkBack remain unverified. |
| Lesson 7 — Navigation, lifecycle, ViewModel, StateFlow and UDF | `ui/Navigation.kt`, `ProgressionViewModel`, `HistoryViewModel`, `StatisticsViewModel` | Home routes to progression/profile, tutorial, history and statistics; ViewModels expose StateFlow and one-shot achievement/level-up notices; tutorial progress is sent through a repository action. Device route/back behavior remains unverified. |
| Lesson 8 — Coroutines, cancellation and repository | `data/progression/ProgressionRepository.kt`, `data/room/RoomGameRepository.kt` | Suspend tutorial writes, Room transactions and reactive Flow data stay behind repository APIs. No REST/Retrofit/Coil is introduced; current requirements are offline and the networking lesson is not a project mandate. |
| Lesson 9 — Flow, Room and SQL | `data/room/Entities.kt`, `Daos.kt`, `SudokuDatabase.kt`, `RoomGameRepository.kt`, `app/schemas/.../4.json` | Room v4 stores attempts, local XP profile, achievement progress, daily completions and tutorial checkpoints. DAO Flow backs aggregates and profile UI; migration 3→4 is additive. Migration tests are compiled but are not reported as executed until connected instrumentation runs. |

### M11 Vietnamese defense note

Room v4 bổ sung bảng attempt để tính win rate đúng từ những lượt được theo dõi; kết quả cũ vẫn nằm trong lịch sử nhưng không được dùng làm mẫu số. Transaction hoàn thành cùng lúc ghi kết quả, trạng thái attempt, XP, daily bonus, tiến độ achievement và xoá game đang chơi. Khóa session giúp thao tác lặp không nhận XP hai lần. `ProgressionViewModel` nhận Flow từ Repository và phát thông báo một lần; Compose hiển thị hồ sơ, lịch Daily UTC và 17 achievement. Tutorial có 5 checkpoint tương tác; ví dụ Naked Pair đánh dấu cả hai ô tạo cặp lẫn ô bị loại ứng viên. Công thức progression là quy tắc nội bộ, không phải rubric giảng viên. Build và JVM tests không chứng minh migration hoặc giao diện chạy thực tế trên thiết bị.
