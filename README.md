# PawCare

Ứng dụng quản lý lưu trú thú cưng dùng React/Vite, Spring Boot 3 và MySQL 8. Backend mặc định dùng cổng 8080 và Vite dùng cổng 5173.

## Tài liệu bài làm

| Tài liệu | Nội dung |
| --- | --- |
| [Đặc tả](specification.md) | Yêu cầu nghiệp vụ, phạm vi, ca biên và điều kiện nghiệm thu |
| [Thiết kế kỹ thuật](technical-design.md) | Kiến trúc, hợp đồng HTTP, cấu trúc MySQL và transaction |
| [Kế hoạch](implementation-plan.md) | Các việc theo thứ tự, điểm kiểm tra và commit thực hiện |
| [Quy ước cho agent](AGENTS.md) | Quy tắc dự án, bảo vệ dữ liệu và bằng chứng chạy thật |
| [Phiếu nộp](submission.md) | Bằng chứng kiểm thử, phản biện agent và lịch sử Git |

## Chạy trên Windows

Chuẩn bị Java 17 trở lên, Gradle, MySQL 8 và Node.js 18 trở lên. Các đường dẫn bên dưới tính từ thư mục chứa README.

1. Bật dịch vụ MySQL. Với cơ sở dữ liệu mới, chạy [database/init.sql](pawcare-clinic/database/init.sql) trong MySQL Workbench để tạo `pawcare_db` và nạp 9 đơn mẫu. Tệp SQL xoá và tạo lại các bảng PawCare, nên chỉ chạy khi khởi tạo hoặc chủ động đặt lại dữ liệu mẫu.
2. Mở PowerShell và chạy backend. Dùng tài khoản MySQL có quyền trên `pawcare_db` và nhập mật khẩu khi PowerShell hỏi.

   ```powershell
   cd pawcare-clinic/backend
   $env:DB_USERNAME = Read-Host 'Tên tài khoản MySQL'
   $password = Read-Host 'Mật khẩu MySQL' -AsSecureString
   $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $password).Password
   gradle bootRun
   ```

   Nếu Gradle chưa có trong `PATH`, gọi `gradle.bat` bằng đường dẫn tới bản cài trên máy. Mở [health của backend](http://localhost:8080/api/health) để kiểm tra kết quả `{"ok":true,"today":"2026-12-20"}` với cấu hình ngày mặc định.

3. Mở một PowerShell khác từ thư mục chứa README và chạy frontend.

   ```powershell
   cd pawcare-clinic/frontend
   npm ci
   npm run dev
   ```

   Mở [PawCare](http://localhost:5173/) và xác nhận danh sách hiển thị 9 đơn nếu vừa nạp mẫu. Chạy `npm run build` ở cùng thư mục để kiểm tra bản build.

## Dữ liệu kiểm thử

Dùng schema riêng trên MySQL 8 cho các ca tạo, huỷ, đổi lịch và hoàn tất. Khởi tạo schema đó từ bộ mẫu, thay tên `pawcare_db` ở câu lệnh `CREATE DATABASE` và `USE` trong bản SQL dùng để kiểm thử. Trước khi khởi động backend, đặt `DB_URL` trỏ tới schema kiểm thử. Khi muốn quay lại bộ dữ liệu bàn giao, bỏ biến `DB_URL` nếu dùng kết nối mặc định hoặc đặt lại về `pawcare_db`, rồi khởi động lại backend.
