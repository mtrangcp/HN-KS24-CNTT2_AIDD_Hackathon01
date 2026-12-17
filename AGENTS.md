# Quy ước làm bài PawCare

- Dùng Java 17, Spring Boot 3, Gradle, MySQL 8 và React/Vite. Giữ cổng 8080 và 5173. Đọc ngày nghiệp vụ từ `PAWCARE_TODAY`, mặc định `2026-12-20`.
- Đặt tên mới bằng tiếng Anh. Kiểm tra dữ liệu ở backend và trả lỗi JSON có trường `error`. Dùng transaction cho thao tác ghi. Kiểm tra sức chứa theo ngày nhận và loại chuồng, trong cùng transaction với thao tác lưu.
- Bảo toàn 9 đơn gốc khi nạp cơ sở dữ liệu mẫu. Chỉ chạy ca kiểm thử thay đổi dữ liệu trên schema kiểm thử. Giữ nguyên `sample-agent.diff`.
- Tuyệt đối không mở, in nội dung hoặc stage `.env`. Chỉ dùng biến môi trường cho thông tin đăng nhập. Kiểm tra danh sách stage để loại trừ các thư mục build, cache và phụ thuộc.
- Ghi yêu cầu và kế hoạch trước khi sửa mã. Mỗi đợt sửa có một commit rõ phạm vi. Chỉ điền bằng chứng trong `submission.md` bằng kết quả quan sát được. Chủ bài tự push và nộp.
