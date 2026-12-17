# Kế hoạch triển khai PawCare

Kế hoạch bám theo [đặc tả nghiệp vụ](specification.md) và [thiết kế kỹ thuật](technical-design.md). Mỗi việc có đầu ra và bước kiểm tra tương ứng. [Tham khảo cách chia việc và rà soát của Superpowers](https://github.com/obra/superpowers/blob/main/skills/writing-plans/SKILL.md#task-structure).

Quy ước, đặc tả và kế hoạch ban đầu nằm trong commit `84b752f`, trước các commit tính năng. Các ca HTTP qua Vite và thao tác Chrome được kiểm tra sau khi đã ghép nối React với API. Bản hiện tại tách riêng tài liệu theo yêu cầu của giáo viên sau khi phần triển khai đã hoàn thành.

## 1. Xác nhận môi trường và lưu bộ khung

- [x] Kiểm tra Java, Gradle, Node.js và dịch vụ MySQL 8. Nạp bộ mẫu bằng [init.sql](pawcare-clinic/database/init.sql) khi schema chưa có bảng.
- [x] Chạy backend và frontend của bộ khung, kiểm tra health trên 8080 và qua Vite trên 5173, đối chiếu 9 đơn trong MySQL và chạy `npm run build`.
- [x] Chốt bộ khung trong commit `5a4ecfe`. Kiểm tra danh sách stage loại trừ `.env` cùng thư mục build, cache và phụ thuộc.

## 2. Chốt nghiệp vụ, API và các ca biên

- [x] Ghi cách sử dụng AI và các quy tắc kiểm chứng trong [AGENTS.md](AGENTS.md).
- [x] Làm rõ các trạng thái, cách tính sức chứa, mốc ngày, phí và các trường hợp lỗi. Xác định API cần cho từng thao tác React.
- [x] So lại đặc tả với bốn vấn đề của đề và gắn các ca biên vào bước kiểm tra tương ứng. Lưu tài liệu trước khi viết mã nghiệp vụ trong commit `84b752f`.

## 3. Triển khai Backend và MySQL

- [x] Bổ sung bảng, chỉ mục, dữ liệu khởi tạo và lớp truy cập MySQL. Kiểm tra bộ 9 đơn còn đủ khi mở rộng schema cũ. [SQL](pawcare-clinic/database/init.sql) · [Model](pawcare-clinic/backend/src/main/java/com/pawcare/model) · [Repository](pawcare-clinic/backend/src/main/java/com/pawcare/repository)
- [x] Triển khai các API và xử lý lỗi. Kiểm tra lần lượt Vấn đề 1 bằng ca lọc, tạo, sức chứa và huỷ, Vấn đề 2 bằng ba mức phí, giới hạn lần đổi và lịch sử, Vấn đề 3 bằng ưu đãi, chuyển trạng thái và báo cáo. [Controller](pawcare-clinic/backend/src/main/java/com/pawcare/controller/StayController.java) · [Service](pawcare-clinic/backend/src/main/java/com/pawcare/service/StayService.java)
- [x] Chạy Gradle và xác nhận các thao tác ghi lưu đúng trong MySQL. Kiểm tra tám yêu cầu đặt cùng ngày và loại chuồng đồng thời chỉ tạo được bốn đơn. Mã của bước này nằm trong commit `a7ec118`.

## 4. Ghép nối và kiểm tra giao diện React

- [x] Nối biểu mẫu, bảng và báo cáo với API. Hiển thị thông báo từ backend và chỉ hiện thao tác ghi đối với đơn BOOKED. [Giao diện](pawcare-clinic/frontend/src/App.jsx) · [CSS](pawcare-clinic/frontend/src/styles.css)
- [x] Trên Chrome, thực hiện tạo, lọc, huỷ, đổi lịch, xem lịch sử, hoàn tất và xem báo cáo. Tải lại trang để kiểm tra dữ liệu và mở Console để kiểm tra lỗi runtime.
- [x] Chạy `npm run build`. Mã giao diện nằm trong commit `b142a12`.

## 5. Rà soát và ghi bằng chứng bàn giao

- [x] Ghi đầu vào và kết quả đã quan sát của ca thành công và lỗi biên. Phân tích ba lỗi, hậu quả và cách sửa, giữ nguyên `sample-agent.diff`. [Phiếu nộp](submission.md)
- [x] Kiểm tra `git diff --stat`, `git diff --check`, lịch sử commit và `git status --short`. Xác nhận ứng dụng bàn giao đọc 9 đơn từ `pawcare_db`. Bằng chứng ban đầu nằm trong commit `b5abd99`.
- [x] Rà lại đường dẫn giữa các tài liệu và tách đặc tả, thiết kế, kế hoạch và hướng dẫn chạy thành từng tệp theo yêu cầu bổ sung.
