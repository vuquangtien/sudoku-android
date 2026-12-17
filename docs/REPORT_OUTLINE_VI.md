# Đề cương báo cáo đồ án Sudoku (tiếng Việt)

Đây là đề cương nội bộ để chuẩn bị nội dung; hiện chưa có rubric, deadline hoặc mẫu định dạng chính thức được xác nhận. Khi giảng viên cung cấp template, điều chỉnh cấu trúc theo hướng dẫn đó. Không điền kết quả test/runtime hoặc hình ảnh chưa thu thập.

## Trang đầu và phần đầu

- Trang bìa: tên đề tài, học phần, thông tin nhóm/sinh viên theo mẫu được yêu cầu khi có; không tự ghi logo/đơn vị như chứng nhận chính thức.
- Tóm tắt tiếng Việt; từ khóa.
- Mục lục, danh mục hình/bảng/thuật ngữ (nếu cần).

## 1. Giới thiệu

1.1 Bối cảnh và động lực của game Sudoku offline.<br>
1.2 Vấn đề và mục tiêu sản phẩm.<br>
1.3 Phạm vi đã thực hiện và ngoài phạm vi (backend, tài khoản, multiplayer, online leaderboard).<br>
1.4 Phương pháp phát triển và tổ chức báo cáo.<br>
1.5 Phân biệt mục tiêu nội bộ với yêu cầu/rubric chính thức; chỉ cập nhật mục này nếu có đề bài xác nhận.

## 2. Phân tích yêu cầu

2.1 Đối tượng sử dụng/persona ngắn gọn.<br>
2.2 User stories và yêu cầu chức năng theo ID từ `docs/PROJECT_SPEC.md`.<br>
2.3 Yêu cầu phi chức năng: offline, khả năng kiểm thử, accessibility mục tiêu, duy trì dữ liệu.<br>
2.4 Use case và luồng Home → Difficulty → Game → Result → History/Statistics; Home → Continue.<br>
2.5 Tiêu chí chấp nhận và bảng truy vết requirement → code → test.<br>
2.6 Giả định, giới hạn và yêu cầu còn chờ giảng viên xác nhận.

## 3. Thiết kế hệ thống

3.1 Tổng quan kiến trúc module `:app` và `:sudoku-engine`.<br>
3.2 Sơ đồ luồng UI → ViewModel/StateFlow → domain/engine → Repository → Room/DataStore.<br>
3.3 UDF, immutable `GameSession`, UI state và event.<br>
3.4 Navigation Compose và vòng đời.<br>
3.5 Coroutine dispatcher, cancellation, timer monotonic.<br>
3.6 Sơ đồ trạng thái game: Generating, Playing, Paused, Completed, lỗi generation/persistence.

## 4. Thiết kế và thuật toán Sudoku

4.1 Luật bảng 9×9, hàng/cột/vùng 3×3, givens và candidate.<br>
4.2 Validate board và phân biệt duplicate conflict với khác nghiệm.<br>
4.3 Backtracking solver, MRV, bitmask, đếm tối đa hai nghiệm.<br>
4.4 Sinh solution và puzzle; loại lần xóa làm mất tính duy nhất; seed/budget/cancel.<br>
4.5 DifficultyRater: singles/search effort, ngưỡng hiện tại và giới hạn human calibration.<br>
4.6 Phân tích complexity và giới hạn thực hành; không suy rộng desktop benchmark sang điện thoại.

## 5. Cài đặt ứng dụng Android

5.1 Toolchain và Gradle multi-module; phiên bản thực tế trong build.<br>
5.2 MainActivity, Compose Material 3 screens, adaptive layout mục tiêu.<br>
5.3 State/recomposition, ViewModel, StateFlow và UDF.<br>
5.4 Gameplay: nhập số, notes, undo, erase, hint, validation, completion.<br>
5.5 Coroutines generation, cancellation và timer lifecycle.<br>
5.6 Navigation và xử lý back/home/continue.<br>
5.7 Settings/History/Statistics/Help và accessibility semantics.

## 6. Thiết kế dữ liệu và persistence

6.1 ER/schema diagram và Room version.<br>
6.2 Entities, keys/constraints, DAO và các truy vấn SQL.<br>
6.3 Repository và mapping domain/database.<br>
6.4 Transaction completion, session ID idempotency, retirement của active row.<br>
6.5 Autosave, snapshot coalescing, bounded queue, critical FIFO barriers/retry.<br>
6.6 Restore sau khởi động/process death, paused state, timer checkpoint.<br>
6.7 DataStore keys/default/error fallback/theme.<br>
6.8 Data-loss boundary, migration policy và tình huống corrupt data.

## 7. Giao diện và trải nghiệm người dùng

7.1 Screen inventory và navigation map.<br>
7.2 Mô tả board, distinction givens/player values, highlight, number pad.<br>
7.3 Light/Dark/System theme.<br>
7.4 Accessibility và target thiết bị/kích thước.<br>
7.5 Chỉ chèn screenshot thật, ghi thiết bị/Android/API và APK checksum. Nếu chưa có thì ghi “chưa thu thập”, không thay bằng Compose preview/mockup.

## 8. Kiểm thử và đánh giá

8.1 Test strategy và phân biệt JVM/fake repository/instrumentation/manual device.<br>
8.2 Unit test engine, GameSession và ViewModel.<br>
8.3 Room/DataStore/Compose instrumentation: ghi rõ compiled hay executed; không đánh đồng hai trạng thái.<br>
8.4 Build/lint, command, exit code, test count, skipped/failure.<br>
8.5 Generator experiment: fixed seeds, denominator gồm failure, success/uniqueness/mismatch/latency.<br>
8.6 Device test theo checklist: model/API, steps, observed outcome, screenshot/log links.<br>
8.7 Kết quả chỉ điền sau khi chạy. Hiện M06 host: 48 engine, 35 app JVM pass; instrumentation build; runtime pending (cập nhật sau xác minh cuối).

## 9. Hạn chế và rủi ro

- Độ khó là proxy, không human-calibrated.
- DataStore/Room/process-death/visual/TalkBack/offline device verification phụ thuộc việc hoàn tất M06 runtime.
- Queue có giới hạn bộ nhớ nhưng I/O latency không bounded; chưa có zero-loss guarantee.
- Dữ liệu chỉ local; không đồng bộ cloud.
- Chưa có yêu cầu giảng viên chính thức xác nhận nếu đến lúc nộp vẫn chưa có rubric.

## 10. Kết luận và hướng phát triển

Tóm lược mục tiêu đã đạt theo bằng chứng; không claim vượt quá kiểm thử. Nêu kết quả học tập Kotlin/Compose/StateFlow/Room/DataStore; hướng tiếp theo chỉ đưa feature mới nếu có yêu cầu/duyệt.

## Tài liệu tham khảo

Chỉ đưa nguồn thực sự đã đọc và trích dẫn trong báo cáo. Dự kiến kiểm tra và ghi đủ tác giả/tổ chức, tiêu đề, URL/phiên bản, ngày truy cập theo format được yêu cầu (nếu có):

1. Android Developers — tài liệu Jetpack Compose, recommended app architecture, Navigation Compose, lifecycle/ViewModel, Room, DataStore, accessibility.
2. Kotlin Documentation — Kotlin language và Coroutines/Flow.
3. Gradle documentation — Wrapper và cấu hình Kotlin DSL; dùng đúng version project.
4. Tài liệu thuật toán Sudoku/constraint search thực sự dùng để giải thích backtracking/MRV (ghi bài/sách chính xác sau khi chọn nguồn).
5. Slide/đề bài môn học chỉ khi chủ dự án có quyền truy cập và đã đối chiếu; không ghi rằng đã đọc slide nếu chưa đọc.

## Phụ lục đề xuất

- A. Ma trận requirement–implementation–test.
- B. DDL/schema Room và ví dụ domain-to-entity mapping.
- C. Test command/output đã thực chạy.
- D. APK checksum, metadata và source checkpoint.
- E. Screenshot/logcat có thật, ẩn thông tin cá nhân.
- F. Glossary Anh–Việt.
