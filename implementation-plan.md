# Đặc tả và kế hoạch PawCare

## API và dữ liệu

| Nghiệp vụ | API | Kiểm chứng |
| --- | --- | --- |
| Danh sách | `GET /api/stays?petName=&status=` | ID tăng dần, tìm một phần tên sau khi trim và bỏ phân biệt hoa thường. Trạng thái được gửi phải thuộc ba giá trị quy định. |
| Tạo đơn | `POST /api/stays` | Tên 1–100 ký tự sau khi trim theo cột MySQL, loại chuồng hợp lệ, ngày lịch hợp lệ từ TODAY, số đêm nguyên 1–30. Ngày nhận và loại chuồng chỉ có tối đa 4 đơn BOOKED. |
| Huỷ đơn | `POST /api/stays/{id}/cancel` | Chuyển BOOKED thành CANCELLED và giữ dòng dữ liệu. Trả 404 nếu thiếu ID, 409 nếu trạng thái không cho phép. |
| Đổi lịch | `POST /api/stays/{id}/reschedule`, body `{ "newDate": "YYYY-MM-DD" }` | Ngày mới khác ngày cũ và từ TODAY. Chặn đơn quá ngày cũ, lần thứ ba và ngày đủ chỗ cùng loại. Phí dựa trên TODAY đến ngày cũ, theo các mức 0%, 15%, 30%. |
| Lịch sử | `GET /api/stays/{id}/history` | Lấy từng lần đổi đã lưu, theo thứ tự thực hiện kể cả khi đơn đã huỷ hoặc hoàn tất. |
| Hoàn tất | `POST /api/stays/{id}/complete`, body có thể chứa `loyaltyCode` | PAW10 giảm 10% cho đơn từ 2 đêm, tối đa 100.000 VND. Mã trống được xem là không sử dụng ưu đãi. Tiền thực thu bằng giá gốc cộng phí trừ giảm giá. |
| Báo cáo | `GET /api/reports/daily?date=YYYY-MM-DD` | Tách sức chứa SMALL/LARGE và tổng hợp số đơn hoàn tất, giá gốc, phí, giảm giá, thực thu theo ngày nhận. Một ngày vắng dữ liệu trả các chỉ số bằng 0 và còn 4 chỗ mỗi loại. |

Ngày lưu trú luôn là ngày lịch, không phụ thuộc múi giờ trình duyệt. Sức chứa tính theo ngày nhận như dữ liệu chấm bài. Đơn mẫu COMPLETED có giá thực thu bằng giá gốc vì chưa có phí và ưu đãi. Một khoá ghi trong MySQL tuần tự hoá các thay đổi đơn để hai yêu cầu đồng thời không giành cùng chỗ hoặc cập nhật chồng trạng thái.

Phạm vi bài là đặt chuồng và ghi nhận thanh toán nội bộ. Không thêm tài khoản đăng nhập ứng dụng, tích hợp cổng thanh toán, hoặc thay đổi ngày mẫu.

## Các bước và điểm kiểm tra

1. Chạy bộ khung thật, đối chiếu health, 9 đơn mẫu và build React. Chốt commit gốc.
2. Bổ sung schema và API danh sách, tạo, huỷ, đổi lịch, lịch sử, hoàn tất và báo cáo. Chạy Gradle và kiểm tra phản hồi thực trên MySQL có 9 đơn mẫu.
3. Nối React với các API. Thử thao tác trên trình duyệt, tải lại để kiểm tra lưu bền và chạy lại `npm run build`.
4. Ghi ca chạy thật và phản biện diff trong phiếu nộp. Rà soát thống kê thay đổi, artefact bị ignore và trạng thái Git trước khi bàn giao.
