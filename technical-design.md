# Thiết kế kỹ thuật PawCare

## Thành phần

React gửi yêu cầu cùng origin tới `/api`. Vite ở cổng 5173 chuyển tiếp sang Spring Boot ở cổng 8080. Controller xử lý kiểu dữ liệu đầu vào, service kiểm tra quy tắc trong [đặc tả](specification.md), repository dùng JPA để đọc và ghi MySQL 8. React tải lại danh sách và báo cáo đang mở sau khi ghi thành công. Lịch sử được lấy lại từ API khi người dùng mở chi tiết.

- [Giao diện React](pawcare-clinic/frontend/src/App.jsx) quản lý biểu mẫu, bộ lọc, thao tác từng đơn và báo cáo. [Cấu hình Vite](pawcare-clinic/frontend/vite.config.js) khai báo proxy.
- [StayController](pawcare-clinic/backend/src/main/java/com/pawcare/controller/StayController.java) xử lý ánh xạ HTTP và [ApiErrorHandler](pawcare-clinic/backend/src/main/java/com/pawcare/controller/ApiErrorHandler.java) chuyển lỗi đầu vào, nghiệp vụ thành JSON `{"error":"…"}`.
- [StayService](pawcare-clinic/backend/src/main/java/com/pawcare/service/StayService.java) quản lý transaction, chuyển trạng thái, phí và tổng hợp báo cáo. [Kho dữ liệu](pawcare-clinic/backend/src/main/java/com/pawcare/repository) truy vấn đơn, lịch sử và khoá ghi.

## Hợp đồng HTTP

| Phương thức và đường dẫn | Đầu vào | Phản hồi thành công |
| --- | --- | --- |
| `GET /api/health` | — | 200, `{ ok, today }` |
| `GET /api/stays` | Tham số tuỳ chọn `petName`, `status`. Muốn lọc mọi trạng thái thì bỏ tham số `status`. | 200, mảng đơn |
| `POST /api/stays` | JSON có `petName`, `ownerName`, `kennelType`, `checkInDate`, `nights` | 201, đơn đã tạo |
| `POST /api/stays/{id}/cancel` | ID trên URL | 200, đơn đã huỷ |
| `POST /api/stays/{id}/reschedule` | ID và JSON `{ "newDate": "YYYY-MM-DD" }` | 200, `{ stay, fee, history }` |
| `GET /api/stays/{id}/history` | ID trên URL | 200, mảng lịch sử theo thứ tự ghi |
| `POST /api/stays/{id}/complete` | ID và JSON tuỳ chọn `{ "loyaltyCode": "PAW10" }` | 200, đơn đã hoàn tất |
| `GET /api/reports/daily` | Tham số bắt buộc `date` | 200, `{ date, small, large, revenue }` |

- Đơn gồm `id`, `petName`, `ownerName`, `kennelType`, `checkInDate`, `nights`, `totalPrice`, `status`, `rescheduleCount`, `totalFee`, `discount` và `finalAmount`. `finalAmount` là `null` khi đơn chưa hoàn tất.
- Mỗi dòng lịch sử có `oldDate`, `newDate`, `daysBefore`, `fee` và `performedOn`. Công suất `small` và `large` cùng có `used`, `remaining`, `total`. `revenue` có `completedCount`, `baseRevenue`, `totalFees`, `totalDiscount`, `netRevenue`.
- Ngày truyền ở dạng chuỗi `YYYY-MM-DD`, số tiền ở dạng số nguyên VND. Điều kiện trả 400, 404 và 409 nằm trong [đặc tả](specification.md).

## Dữ liệu và tính nhất quán

| Bảng | Vai trò |
| --- | --- |
| `stays` | Lưu đơn và các khoản tiền. Chỉ mục `idx_stays_capacity` phục vụ tra cứu theo ngày nhận, loại chuồng và trạng thái. |
| `reschedule_logs` | Lưu lịch sử có khoá ngoại `stay_id` tới `stays.id`. Truy vấn lịch sử theo ID tăng dần. |
| `booking_write_lock` | Chứa một dòng khoá để tuần tự hoá các thao tác ghi đơn của ứng dụng. |

Service lấy khoá bằng `SELECT … FOR UPDATE` trước khi đọc đơn hoặc số chỗ để ghi. Khoá được giữ tới lúc commit hoặc rollback. Vì thế hai yêu cầu đồng thời không thể cùng nhận chỗ thứ tư, và đổi lịch ghi cả đơn lẫn lịch sử trong một giao dịch. Cách dùng một dòng khoá phù hợp với ứng dụng nội bộ nhỏ, đổi lại các thao tác ghi ở những ngày khác nhau cũng chờ nhau.

[SQL khởi tạo](pawcare-clinic/database/init.sql) dựng lại bộ 9 đơn mẫu. Với cơ sở dữ liệu đã có bảng cũ, Hibernate bổ sung schema khi khởi động. [BookingWriteGate](pawcare-clinic/backend/src/main/java/com/pawcare/repository/BookingWriteGate.java) khởi tạo dòng khoá và điền số tiền thực thu còn thiếu cho các đơn đã hoàn tất.
