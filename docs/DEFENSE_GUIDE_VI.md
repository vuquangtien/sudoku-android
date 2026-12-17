# Hướng dẫn chuẩn bị bảo vệ — 45 câu hỏi gợi ý

Đây là bộ câu hỏi luyện tập theo source hiện tại, không phải câu hỏi chính thức của giảng viên. Hãy tự mở file, lần theo luồng dữ liệu và trả lời bằng lời của mình. Không học thuộc claim runtime chưa được xác minh.

## Cơ bản

### 1. Ứng dụng giải quyết việc gì?
Sudoku offline 9×9: tạo puzzle, chơi, lưu game và xem kết quả/lịch sử/thống kê. Điểm vào Android ở `MainActivity.kt`; các màn hình được nối trong `ui/Navigation.kt`.

### 2. Vì sao dùng Kotlin và Android native?
Project áp dụng Kotlin và Android/Compose, đồng thời chỉ cần chạy trên Android. Engine Kotlin/JVM có thể kiểm thử không khởi chạy Android.

### 3. Vì sao tách `:app` và `:sudoku-engine`?
Quy tắc, solver và generator không cần UI/framework; app tiêu thụ API engine. Module engine có thể test JVM và không phụ thuộc Android.

### 4. SudokuBoard biểu diễn ô trống thế nào?
Giá trị 0 biểu diễn ô trống, 1–9 là chữ số. Xem `sudoku-engine/.../model/SudokuBoard.kt`; board được tạo/cập nhật qua API bất biến.

### 5. Givens được bảo vệ ở đâu?
`GameSession.enterDigit`, `erase`, `requestHint` kiểm tra ô given. `SudokuGameplay.proposeMove` cũng từ chối given; completion kiểm tra given invariant.

### 6. Notes khác Value mode thế nào?
`GameSession.enterDigit` ở Notes mode bật/tắt note cho ô trống; Value mode ghi chữ số. Nhập value/hint xóa note ô đó; Undo khôi phục notes cùng board.

### 7. Undo phục hồi những gì?
`UndoSnapshot` giữ board, notes, selected cell và input mode. `undo()` khôi phục chúng; mistake/hint totals và timer không bị lùi.

### 8. Hint làm gì?
`SudokuGameplay.hint` chọn ô trống hoặc sai theo solution; `GameSession.requestHint` áp dụng số solution, xóa note ô đó và tăng hint count.

### 9. Mistake được đếm theo luật nào?
`GameSession.enterDigit` tăng mistake khi số nhập được chấp nhận nhưng khác solution. Conflict hàng/cột/vùng được tính riêng để hiển thị; recomposition không đổi counter.

### 10. Khi nào thắng?
`SudokuGameplay.checkCompletion` yêu cầu board hoàn chỉnh, trùng solution, không conflict và không đổi givens. Không chỉ dựa vào số ô đã điền.

## Android UI và kiến trúc

### 11. Compose nằm ở đâu?
Root `SudokuApp` trong `ui/Navigation.kt` gọi `NavHost`; các composable ở `ui/screens/`. `MainActivity` chỉ cài Compose content.

### 12. Recomposition là gì trong app này?
Composable đọc state; khi StateFlow phát `GameUiState` mới, collector cập nhật và Compose dựng lại phần UI phụ thuộc state đó. Composable không tự tăng mistake.

### 13. Single source of truth của game là gì?
`GameViewModel.uiState` chứa `CurrentGameState.Active(GameSession)`. Room là snapshot bền gần nhất, không phải board thứ hai để UI sửa.

### 14. UDF thể hiện ra sao?
GameScreen gửi `GameEvent` lên `GameViewModel.onEvent`; ViewModel/domain tạo state mới qua StateFlow. State đi xuống UI, event đi lên.

### 15. Vì sao dùng ViewModel?
`GameViewModel` giữ session khi đổi destination/rotation và tách logic khỏi composable. Process death cần Room restore riêng; ViewModel không tự khôi phục sau khi process bị hủy.

### 16. StateFlow khác Flow thế nào?
StateFlow giữ giá trị UI hiện tại và phát state mới. Flow trong Repository biểu diễn truy vấn history/statistics/settings thay đổi theo thời gian.

### 17. Navigation hoạt động ra sao?
`Navigation.kt` định nghĩa Home, Difficulty, Game, Result, Statistics, History, Settings, Help. `openHome`/`openResult` dùng `popUpTo`; GameViewModel giữ session qua destinations.

### 18. Theme được áp dụng thế nào?
DataStore phát `ThemeMode`; `SudokuApp` collect preferences và gọi `SudokuTheme` trong `ui/theme/Theme.kt` để chọn System/Light/Dark.

### 19. Accessibility hiện làm gì?
Cells và controls có semantics/content descriptions trong screens. Đây mới là source-level support; TalkBack chưa được kiểm tra trên thiết bị ở M06.

## Sudoku algorithms

### 20. Backtracking là gì?
Solver thử candidate hợp lệ vào ô trống, đi sâu đệ quy; khi nhánh không thể hoàn thành thì bỏ lựa chọn và thử nhánh khác. Xem `SudokuSolver.Search`.

### 21. MRV là gì?
Minimum Remaining Values chọn ô trống có ít candidate nhất. Nó phát hiện nhánh bế tắc sớm và giảm tìm kiếm thực tế, nhưng không đổi worst-case exponential.

### 22. Solver có sửa board của caller không?
Không. `countSolutions` tạo search từ `board.copyValues()`; arrays mutable chỉ tồn tại bên trong solver.

### 23. Làm sao nhận biết 0, 1, nhiều nghiệm?
`countSolutions(limit=2)` dừng khi đủ hai. 0 là vô nghiệm; 1 sau khi duyệt hết là duy nhất; 2 nghĩa ít nhất hai. Budget/cancel trả result riêng.

### 24. Vì sao generator cần nghiệm duy nhất?
Nếu có nhiều nghiệm thì đáp án/hint không xác định duy nhất. Generator chỉ giữ lần xóa ô khi solver đếm đúng một nghiệm.

### 25. Generator có thể chạy vô hạn không?
`GenerationConfiguration` đặt search/generation budget và hỗ trợ cancellation; nếu không đạt điều kiện thì trả failure cụ thể. Success rate vẫn phụ thuộc seed/config.

### 26. Seed dùng làm gì?
Seed điều khiển random để chạy tái lập trong cùng implementation/config. Nó hỗ trợ debug/test, không bảo đảm mọi seed thành công.

### 27. Độ khó được đánh giá ra sao?
`DifficultyRater.assess` dùng singles/technique và search effort làm proxy. Đây chưa phải thang điểm hiệu chuẩn với người chơi.

### 28. Độ phức tạp solver thế nào?
Backtracking có worst-case exponential theo số ô trống và nhánh candidate. MRV, bitmask và early termination giảm công việc thường gặp; cần đo thiết bị trước khi claim mobile latency.

## Persistence và concurrency

### 29. Repository Pattern ở đâu?
`GameRepository` là interface; `RoomGameRepository` hiện thực bằng Room. ViewModel phụ thuộc interface để có thể test bằng fake repository.

### 30. Entity, DAO, Database khác nhau ra sao?
Entity mô tả row/table (`Entities.kt`), DAO khai báo truy vấn/Flow (`Daos.kt`), `SudokuDatabase.kt` giữ schema/version và cung cấp DAO.

### 31. Vì sao completion dùng transaction?
`recordCompletion` chèn history theo session ID rồi xóa active row trong cùng transaction. Cả hai cùng commit hoặc rollback; idempotency key chặn bản ghi trùng.

### 32. Flow hỗ trợ history/statistics thế nào?
DAO phát Flow; repository map entity/aggregate thành domain; History/Statistics ViewModel đưa sang UI state. Completion làm query phát dữ liệu mới.

### 33. DataStore lưu gì?
`DataStoreSettingsRepository` lưu theme, error feedback và highlight preferences. Giá trị mặc định ở `AppPreferences`; invalid theme fallback về System.

### 34. Game phục hồi ra sao?
ViewModel tải snapshot; mapper kiểm tra dữ liệu trên worker dispatcher; session được phục hồi paused và downtime không tính giờ. Process-death restore thực tế vẫn chờ device verification.

### 35. Backpressure có chặn UI không?
Source review: enqueue gọi `Channel.trySend` không suspend; Room operation chạy trong `withContext(ioDispatcher)`. Đây không phải phép đo UX; chỉ test trên thiết bị mới đánh giá responsiveness/ANR thực tế.

### 36. Queue đầy hoặc database lỗi thì sao?
Queue pressure hiện thành saving/error; Save cùng session được coalesce; critical operation giữ FIFO barrier. Queue-pressure operation chạy sau các mục cũ; lỗi storage thật yêu cầu explicit retry. M06 JVM tests cover các nhánh này, nhưng UI/Room lỗi thật chưa runtime-verified.

### 37. Timer có dùng wall clock không?
Không; session dùng monotonic time source. Hiển thị cập nhật mỗi giây, checkpoint lưu mỗi 15 giây. Đây là chu kỳ dự kiến, không phải cam kết giới hạn mất dữ liệu.

### 38. Coroutine cancellation xử lý thế nào?
Generation có request ID, job cancel và cancellation signal; kết quả cũ bị bỏ. Repository rethrow `CancellationException`. Xem `GameViewModel.startGeneration` và `RoomGameRepository`.

## Kiểm thử và giới hạn

### 39. Fake repository test chứng minh điều gì?
Nó kiểm tra quyết định/state transition của ViewModel với repository mô phỏng; không chứng minh SQLite transaction, DataStore file hay Android rendering.

### 40. Instrumentation đã chạy chưa?
M06 biên dịch tám scenario nhưng chưa chạy vì ADB không có thiết bị. Không gọi đây là test đã pass.

### 41. Vì sao không có REST/Retrofit?
Gameplay, generation, history và settings hiện offline/local; chưa có tính năng online cần server. Đây là lựa chọn nội bộ, không phải yêu cầu giảng viên.

### 42. Room migration hiện thế nào?
Schema version 1 được export. Khi đổi schema phải tăng version, viết/test migration và cập nhật export; không dùng destructive fallback như giải pháp thường xuyên.

### 43. M06 tìm được lỗi nào?
Queue đầy có thể khiến Install mới chạy trước các operation cũ; regression test tái hiện session cũ ghi sau session mới. Worker được sửa để drain FIFO trước critical barrier. Completion failure cũng được giữ chờ retry.

### 44. Hạn chế lớn nhất là gì?
Chưa xác minh runtime, Room/DataStore thiết bị, process death, visual/TalkBack/offline; độ khó chưa human-calibrated; storage latency không có deadline; dữ liệu chỉ local.

### 45. Vì sao chưa thể nói release-ready?
Thiếu install/launch thật, connected tests, manual workflow, process-death restore, screenshot và accessibility evidence. APK build chỉ chứng minh compile/package.

## Cách luyện

Trả lời mỗi câu trong 30–60 giây rồi mở đúng hàm để đối chiếu. Với thuật toán, vẽ một ví dụ vài ô; với persistence, phân biệt UI state, queued write và committed transaction. Nếu source cuối thay đổi, cập nhật câu trả lời theo code thay vì học thuộc tài liệu này.
