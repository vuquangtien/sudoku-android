# Kịch bản demo Sudoku (5–7 phút)

**Tình trạng:** Bản nháp chuẩn bị. Chỉ dùng làm demo sản phẩm sau khi M06 có bằng chứng chạy trên thiết bị. Hiện chưa có thiết bị, screenshot hay xác nhận runtime; không mô tả các kết quả dự kiến như kết quả đã kiểm chứng.

## Chuẩn bị trước

1. Dùng thiết bị/profile test riêng và APK đã qua cổng M06; ghi checksum APK vào slide/biên bản.
2. Xác nhận game offline vẫn mở được, theme hoạt động, dữ liệu demo không chứa thông tin cá nhân.
3. Tạo một ván thật trong ứng dụng, chơi trước đến gần hoàn thành nhưng chưa giải xong. Giữ lại trạng thái đó để thao tác vài nước cuối trực tiếp trong demo. Không sửa database hoặc dùng fixture test để giả làm kết quả người chơi.
4. Nếu muốn trình bày process-death restore, kiểm tra trước trên cùng thiết bị: lưu ván, force-stop/kill theo QA checklist, mở lại và xác nhận game được phục hồi ở trạng thái pause.
5. Tắt thông báo nhạy cảm; kiểm tra cáp/hiển thị và có pin đủ. Không xóa dữ liệu ứng dụng để làm mới demo.

## Kịch bản chính — khoảng 6 phút

| Thời gian | Thao tác và lời dẫn |
|---|---|
| 0:00–0:25 | **Home.** “Đây là Sudoku native Android, chạy offline. Từ Home có thể tạo ván, tiếp tục ván lưu, xem lịch sử/thống kê, cài đặt và trợ giúp.” Chỉ nêu hành vi đã được kiểm tra trên thiết bị. |
| 0:25–0:55 | Chọn **New Game**, vào màn chọn Easy/Medium/Hard, chọn đúng mức cho demo. “Engine tạo bàn có nghiệm duy nhất; nhãn độ khó là đánh giá thuật toán, chưa được hiệu chuẩn bằng nghiên cứu người chơi.” |
| 0:55–1:35 | **Game.** Chỉ ra ô givens và ô người chơi, hàng/cột/vùng liên quan, số trùng và timer. Chọn một ô trống, nhập một số hợp lệ. Nếu cần minh họa sai, nhập một giá trị sai với nghiệm; giải thích bộ đếm mistake đếm số lần nhập khác nghiệm, còn rule conflict là một phản hồi riêng. Hoàn tác nếu cần. |
| 1:35–2:20 | Bật **Notes**, thêm/bỏ một ghi chú; chuyển về Value mode; **Undo**, **Erase**, rồi **Hint**. “Mỗi thao tác thay đổi session bất biến và được ghi thành snapshot; hint dùng nghiệm đã xác thực và tăng bộ đếm hint.” |
| 2:20–3:00 | **Pause** rồi **Resume**; quay Home và chọn **Continue**. Nếu đã kiểm tra process death, trình bày việc mở lại game paused sau force-stop như kịch bản riêng, không gọi Activity recreation là process death. |
| 3:00–4:00 | Quay lại ván đã chuẩn bị gần hoàn thành. Điền một vài ô cuối bằng số thật, hoàn tất bảng và chờ điều hướng **Result**. “Chiến thắng chỉ khi bàn đầy, hợp lệ và trùng nghiệm.” Không dùng lời dẫn này như bằng chứng runtime trước khi thực sự test. |
| 4:00–4:45 | **Result.** Đọc difficulty, thời gian chơi, mistakes, hints. Mở **History**, chỉ ra bản ghi theo thời gian; mở **Statistics**, giải thích số liệu được truy vấn từ các ván hoàn thành thật. |
| 4:45–5:25 | **Settings.** Đổi theme sang Dark, trở lại bàn để cho thấy theme được áp dụng; nếu thời gian cho phép mở lại Settings. Giải thích đây là Preferences DataStore, cài đặt highlight không thay luật thắng. |
| 5:25–6:10 | **Architecture.** Trình bày luồng: Compose event → `GameViewModel`/StateFlow → `GameSession` và Sudoku Engine; persistence đi qua Repository đến Room; preference đi qua DataStore. “Không dùng server/REST vì tính năng Sudoku hiện tại offline-first.” |
| 6:10–6:30 | **Kết.** Nêu giới hạn thật: difficulty proxy, dữ liệu local, và chỉ tuyên bố các kiểm thử runtime đã thực sự chạy. Mời câu hỏi. |

## Bản dự phòng — khoảng 2–3 phút

Nếu live demo bị gián đoạn nhưng đã có bằng chứng M06: trình bày một video/screenshot thật ghi từ cùng APK đã xác minh (giữ metadata/checksum), sau đó tập trung vào hai điểm: (1) thao tác ghi board/note/undo qua bounded queue và cách retry lỗi; (2) Room completion transaction cộng lịch sử/thống kê. Không cắt ghép để che lỗi hoặc trình bày preview như screenshot thiết bị.

Nếu chưa có thiết bị hoặc chưa có bằng chứng runtime, không dùng video/mockup giả lập. Chuyển sang **demo mã nguồn và test host-side**: cho xem `GameViewModelTest` về saturation/completion retry, `SudokuSolverTest`/generator tests, sơ đồ Room và StateFlow. Nói rõ đây là demo implementation/tests, còn Android runtime chưa được xác minh.

## Câu chuyển lời ngắn

- “Màn hình chỉ render state; trạng thái authoritative nằm trong ViewModel và `GameSession`.”
- “Room là bản lưu bền gần nhất; UI có thể đổi trước khi transaction xác nhận, vì vậy ứng dụng hiển thị saving/error.”
- “Queue có giới hạn 32 mục, gộp các snapshot Save cùng session; thao tác quan trọng giữ thứ tự.”
- “Đây là quyết định kỹ thuật của nhóm, không phải yêu cầu rubric mà chúng em khẳng định giảng viên đã đưa ra.”
