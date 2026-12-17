# Hướng dẫn đọc source Sudoku (tiếng Việt)

Tài liệu này giải thích implementation hiện có để chủ dự án tự đọc và trình bày. Đây không phải nội dung học thuộc. Mở từng file, lần theo dữ liệu đầu vào, trạng thái trả về và test tương ứng. Trạng thái runtime trên Android vẫn chờ M06 device verification.

## 1. Cấu trúc tổng thể

```text
Compose UI → GameEvent → GameViewModel → GameSession / Sudoku Engine
                                ├─ GameRepository → Room (game/history)
                                └─ SettingsRepository → Preferences DataStore
```

`:sudoku-engine` là module Kotlin/JVM thuần, không phụ thuộc Android. `:app` chứa Activity, Compose, ViewModel và lớp data Android.

## 2. Các khái niệm Kotlin

- **Class và data class:** `SudokuBoard`, `GameSession`, `GameUiState`, `GenerationConfiguration`, các Room entity. Data class phù hợp với giá trị so sánh/copy; `GameSession` giữ constructor riêng để kiểm soát invariant.
- **Sealed interface/result:** `GenerationResult`, `SolveResult`, `CurrentGameLoad`, `PersistenceWriteResult`, `GameEvent` biểu diễn các nhánh có tập trạng thái xác định. `when` có thể kiểm tra đủ case.
- **Function:** mỗi thao tác như `enterDigit`, `pause`, `countSolutions`, `recordCompletion` có đầu vào/đầu ra rõ; tách được logic game khỏi giao diện.
- **Immutable update:** thao tác board tạo board/session mới thay vì sửa mảng đang dùng. UI quan sát bản state mới qua StateFlow.

## 3. Sudoku Engine, solver và generator

### Board, validation, candidates

- `sudoku-engine/src/main/kotlin/dev/tien/sudoku/engine/model/SudokuBoard.kt`: mô hình bàn 9×9, ô trống bằng 0; tạo board/đổi giá trị qua API bất biến và trả bản sao khi lấy dữ liệu nội bộ.
- `.../CellIndex.kt`: vị trí hàng/cột, index phẳng và vùng 3×3.
- `.../validation/SudokuValidator.kt`: `validate`, `findConflicts`, `conflictsAt`, `candidates`, `isLocallyValid`, `isComplete`.
- `.../gameplay/SudokuGameplay.kt`: `proposeMove` phân biệt lỗi luật với khác nghiệm; `hint` chọn ô cần sửa theo nghiệm; `checkCompletion` chỉ báo complete khi bảng trùng solution và không xung đột.

### Backtracking và MRV

- `.../solver/SudokuSolver.kt`: `solve` và `countSolutions` tạo trạng thái làm việc từ bản sao board, dùng row/column/region bit masks để truy vấn ứng viên.
- **Backtracking:** chọn một ô trống, thử ứng viên hợp lệ, đệ quy; nếu nhánh thất bại thì gỡ số và thử nhánh kế. Đây là tìm kiếm có quay lui.
- **MRV (Minimum Remaining Values):** chọn ô trống có ít ứng viên hợp lệ nhất trước. Nếu một ô không còn ứng viên, nhánh bị loại sớm; nếu chỉ còn một ứng viên, nhánh đó được áp ngay.
- `countSolutions(limit=2)` dừng khi đủ limit, giúp phân biệt 0, 1 và ít nhất 2 nghiệm mà không cần đếm hết. Có giới hạn node tìm kiếm và tín hiệu cancellation.
- `seed` có thể xáo thứ tự chọn/ứng viên để chạy tái lập. Seed làm kết quả có thể lặp lại, không tự nó chứng minh chất lượng.

### Sinh đề và độ khó

- `.../generator/SudokuGenerator.kt`: `GenerationConfiguration`, `GenerationMetrics`, `GenerationResult`, `SudokuGenerator.generate`.
- Generator tạo một board hoàn chỉnh hợp lệ, thử bỏ các ô, gọi đếm nghiệm với giới hạn 2 và chỉ giữ puzzle khi còn đúng một nghiệm. Search budget/cancellation giới hạn công việc; nếu không đạt điều kiện, trả failure cụ thể thay vì giả nhãn hoặc lặp vô hạn.
- `.../rating/DifficultyRater.kt`: `DifficultyRater.assess` áp dụng kỹ thuật đơn giản (naked/hidden singles) và chỉ số tìm kiếm để ước lượng EASY/MEDIUM/HARD.
- Đây là **solver-profile proxy**, không phải thang điểm đã được hiệu chuẩn với người chơi. 300 canonical và 30 holdout thành công là kết quả trên seed đã chạy, không bảo đảm mọi seed hay tốc độ trên điện thoại.

## 4. Gameplay domain và trạng thái UI

- `app/src/main/java/dev/tien/sudoku/game/GameSession.kt`: trạng thái một ván gồm puzzle/solution, board hiện tại, given, notes, selected cell, input mode, mistakes, hints, undo history, elapsed time và status. Hàm tiêu biểu: `enterDigit`, `erase`, `undo`, `requestHint`, `pause`, `resume`, `restart`, `snapshotForPersistence`.
- Mistake policy hiện tại: mỗi lần nhập giá trị không khớp nghiệm tăng bộ đếm một lần; xung đột row/column/region được xác định riêng để hiển thị. Recomposition không làm tăng mistake vì bộ đếm chỉ thay trong sự kiện nhập.
- Notes lưu mask chữ số cho mỗi cell; khi nhập value/hint thì notes của cell đó xóa; Undo snapshot phục hồi board/notes/selection/mode. Timer không đi lùi theo Undo; mistake/hint totals không bị hoàn tác.
- `app/src/main/java/dev/tien/sudoku/ui/viewmodel/GameViewModel.kt`: authoritative live state là `MutableStateFlow<GameUiState>` nội bộ, công khai read-only `StateFlow`. `onEvent(GameEvent)` là điểm nhận input; ViewModel gọi transition domain, cập nhật state và phát effect một lần.
- UDF: UI chỉ đọc state và gửi event lên; không giữ một board Sudoku thứ hai có thể lệch với session.
- `GameViewModel` chạy generation bằng coroutine trên worker dispatcher. `generationRequestId` loại kết quả cũ; job cancellation truyền tới engine. Timer đo thời gian bằng monotonic time source, cập nhật hiển thị mỗi giây và checkpoint persistence 15 giây.

## 5. Compose, state và navigation

- `app/src/main/java/dev/tien/sudoku/MainActivity.kt`: Activity gọi `setContent` mở root Compose.
- `.../ui/Navigation.kt`: `SudokuApp` thu preferences và tạo `NavHost`; Activity-scoped `GameViewModel` giữ session khi đổi destination. `LaunchedEffect` nhận effect kết thúc; `LifecycleEventEffect(ON_STOP)` gửi sự kiện pause khi app rời foreground, bỏ qua rotation.
- `.../ui/screens/`: Home, Difficulty, Game, Result, History, Statistics, Settings, Help. Composable nhận immutable state và callback; khi StateFlow phát state mới, Compose recomposes phần phụ thuộc state đó.
- `.../ui/theme/Theme.kt`: Material 3 System/Light/Dark color scheme.
- `HistoryScreen` dùng lazy list cho số lượng bản ghi thay đổi; GameScreen vẽ 9×9 grid. Semantics/label giúp TalkBack hiểu ô và controls, nhưng hành vi TalkBack thực tế chưa kiểm thử.
- Navigation Compose quản lý back stack. `openHome()`/`openResult()` dọn các màn hình phía trên Home để tránh stack trùng.

## 6. Coroutines và autosave

- Coroutines giúp generation và repository I/O không thực hiện đồng bộ trên main thread. `RoomGameRepository` gọi database trong `withContext(ioDispatcher)`; game worker mặc định `Dispatchers.Default`.
- M06: `persistenceRequests` là channel giới hạn 32. `trySend` không suspend UI thread; queue đầy được báo thành saving/error. Snapshot Save cùng session coalesce; Install/Complete/Abandon/Discard là thao tác quan trọng giữ FIFO barrier.
- Một actor tuần tự xử lý persistence; khi queue pressure để lại critical operation, nó đợi các mục trước đó drain rồi mới thực hiện thao tác này. Lỗi ghi critical thật giữ trạng thái chờ explicit retry.
- **Giới hạn:** channel bounded giảm tăng bộ nhớ, không giới hạn thời gian DB. State UI đổi trước khi Room xác nhận. App kill có thể làm mất thao tác chưa commit. Không gọi đây là zero-loss.
- `GameSessionSnapshot.kt` biểu diễn snapshot domain cho repository. Process restore đọc snapshot, kiểm tra invariant trên worker dispatcher và phục hồi game ở trạng thái paused; downtime không tính giờ. Cần thiết bị để kiểm chứng thực tế.

## 7. Room, DAO, SQL, Repository và transaction

- `app/src/main/java/dev/tien/sudoku/data/GameRepository.kt`: interface app-facing; ViewModel không phụ thuộc Room entity.
- `.../data/room/Entities.kt`: `ActiveGameEntity`, undo rows và `GameHistoryEntity` là bảng Room.
- `.../room/Daos.kt`: DAO định nghĩa truy vấn suspend/Flow; lịch sử order mới nhất trước; SQL aggregate dùng `COUNT`, `SUM`, `AVG`, `MIN`.
- `.../room/SudokuDatabase.kt`: database/schema version.
- `.../room/EntityMapper.kt`: encode/decode boards, notes, undo và validate invariants trước khi restore.
- `.../room/RoomGameRepository.kt`: chuyển domain↔entity và truy vấn. `recordCompletion` transactionally chèn history theo session ID idempotency key rồi xóa active game. Duplicate trả `AlreadyRecorded`.
- Transaction đảm bảo hai thay đổi completion cùng commit hoặc cùng rollback. Unit tests/fake tests không thay thế instrumentation: actual transaction trên Android vẫn chờ device run.

## 8. DataStore và settings

- `app/src/main/java/dev/tien/sudoku/data/settings/SettingsRepository.kt`: `DataStoreSettingsRepository` lưu ThemeMode, error feedback và highlight preferences. Default là System/true; giá trị theme không hợp lệ fallback về System.
- Preferences phát qua Flow; Compose thu bằng lifecycle-aware collection và áp theme/highlight. DataStore dùng application context/single instance. Việc file tồn tại sau restart cần xác minh bằng instrumentation/device.

## 9. Test và cách tự học

1. Bắt đầu ở `SudokuBoardTest`, `SudokuSolverTest`, `SudokuGeneratorTest` để hiểu engine.
2. Đọc `GameSessionTest` để xem thao tác domain và invariant.
3. Đọc `GameViewModelTest` để xem event, state transition, cancel/retry, timer và persistence queue behavior.
4. Đọc mapper tests cho snapshot round-trip/corrupt data; đọc Room/DataStore instrumentation để hiểu test real storage. Chúng đã biên dịch nhưng chưa chạy trên thiết bị.
5. Chọn một thao tác (ví dụ Hint), lần từ nút GameScreen → GameEvent.RequestHint → `GameViewModel.requestHint()` → `GameSession.requestHint()` → repository Save → Room mapper.
6. Sau khi hiểu call path, thử giải thích bằng lời mà không nhìn tài liệu; nếu không giải thích được một nhánh, đọc test và tự vẽ luồng dữ liệu.

## 10. Hạn chế cần nói đúng khi bảo vệ

- Chưa có runtime/device evidence tại thời điểm tài liệu này soạn.
- Difficulty là proxy thuật toán, chưa khảo sát người chơi.
- Dữ liệu local; không cloud sync, tài khoản hay online leaderboard.
- Persistence là asynchronous, không có đảm bảo thời gian mất dữ liệu tối đa khi storage chậm/lỗi.
- API REST/Retrofit/Coil không được dùng vì không có nhu cầu online trong phạm vi hiện tại.
- Không có rubric/format chính thức do giảng viên xác nhận; cấu trúc project là quyết định nội bộ.
