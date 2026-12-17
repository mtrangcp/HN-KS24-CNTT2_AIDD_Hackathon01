# Đặc tả yêu cầu PawCare

## Mục tiêu và phạm vi

PawCare là ứng dụng nội bộ cho lễ tân đặt và quản lý đơn lưu trú, chốt số tiền khi khách đón thú cưng và tra cứu công suất, doanh thu theo ngày. Bài gồm ba nhóm chức năng trên React, Spring Boot và MySQL, cùng phần phản biện bản sửa của agent trong [phiếu nộp](submission.md).

Phạm vi ngoài bài gồm tài khoản đăng nhập ứng dụng, cổng thanh toán, gửi thông báo, quản lý chuồng vật lý riêng lẻ và phân bổ chuồng theo từng đêm. Sức chứa trong đề tính theo ngày nhận chuồng.

## Quy tắc chung

- Ngày nghiệp vụ lấy từ `PAWCARE_TODAY`, mặc định `2026-12-20`. Ngày đầu vào phải là ngày lịch có thật theo `YYYY-MM-DD`. Một ngày trùng TODAY được chấp nhận khi đặt mới hoặc chọn ngày nhận mới.
- Mỗi ngày nhận có tối đa 4 đơn `BOOKED` loại SMALL và 4 đơn `BOOKED` loại LARGE. Các đơn `CANCELLED` và `COMPLETED` không chiếm chỗ theo cách đếm này.
- Bộ dữ liệu mẫu có 9 đơn, gồm Milo #1 nhận ngày 25/12, Bong #2 ngày 22/12, Lucky #3 ngày 20/12, Kiki #4 đã huỷ, Max #5 đã hoàn tất và bốn đơn SMALL #6–#9 nhận ngày 26/12. Chi tiết ngày, giá và trạng thái nằm trong [SQL mẫu](pawcare-clinic/database/init.sql).
- Mỗi đơn chỉ chuyển từ `BOOKED` sang `CANCELLED` hoặc `COMPLETED`. Đổi lịch giữ trạng thái `BOOKED`. Đơn đã huỷ hoặc hoàn tất vẫn xuất hiện trong danh sách và xem được lịch sử.

## Vấn đề 1. Danh sách, tạo và huỷ đơn

| Nghiệp vụ | Điều kiện nghiệm thu |
| --- | --- |
| Danh sách và bộ lọc | Sắp xếp theo ID tăng dần. Tìm một phần tên thú cưng, bỏ khoảng trắng hai đầu và không phân biệt hoa thường. Có thể kết hợp với trạng thái. Bỏ qua tham số trạng thái để lấy mọi trạng thái, trả 400 nếu truyền giá trị ngoài `BOOKED`, `CANCELLED`, `COMPLETED`. |
| Tạo đơn | Nhận tên thú cưng, tên chủ, loại chuồng, ngày nhận và số đêm. Tên phải có nội dung sau khi cắt khoảng trắng và vừa giới hạn 100 ký tự của cột. Loại chuồng là SMALL hoặc LARGE. Số đêm là số nguyên từ 1 đến 30 và ngày nhận phải từ TODAY. Dữ liệu sai trả 400. |
| Sức chứa và giá | Trả 409 nếu đã đủ 4 đơn BOOKED cùng ngày và loại chuồng. Giá SMALL là 200.000 VND/đêm, LARGE là 250.000 VND/đêm. Tạo thành công trả 201 kèm đơn BOOKED và `totalPrice` bằng giá một đêm nhân số đêm. |
| Huỷ đơn | Trả 404 nếu không có ID tương ứng, 409 nếu đã huỷ hoặc hoàn tất. Thành công trả 200 với trạng thái CANCELLED và giữ dòng trong MySQL. |

## Vấn đề 2. Đổi lịch và lịch sử

Chỉ đổi đơn BOOKED có ngày nhận cũ từ TODAY. Đơn không tồn tại trả 404. Đơn sai trạng thái, đã qua ngày nhận cũ, đã đổi đủ hai lần hoặc ngày mới đầy chuồng cùng loại trả 409. Ngày mới thiếu, sai định dạng, không có thật, trùng ngày cũ hoặc trước TODAY trả 400.

| Số ngày từ TODAY đến ngày nhận hiện tại | Phí lần đổi |
| --- | --- |
| Từ 3 ngày | 0 VND |
| 1 hoặc 2 ngày | 15% của `totalPrice`, làm tròn đến VND |
| 0 ngày | 30% của `totalPrice`, làm tròn đến VND |

Đổi thành công trả 200 kèm đơn đã đổi ngày, phí của lần đổi và lịch sử. MySQL lưu ngày cũ, ngày mới, số ngày báo trước, phí và ngày thực hiện, đồng thời tăng `rescheduleCount` và cộng phí vào `totalFee`. Mở lại đơn hoặc tải lại trang vẫn xem được lịch sử theo thứ tự các lần đổi.

## Vấn đề 3. Hoàn tất đơn và báo cáo ngày

- Chỉ hoàn tất đơn BOOKED. ID không tồn tại trả 404. Đơn đã huỷ hoặc hoàn tất trả 409. Bỏ trống mã ưu đãi thì giảm 0 VND. `PAW10` giảm 10% trên `totalPrice` cho đơn từ 2 đêm, làm tròn đến VND và tối đa 100.000 VND. Mã sai hoặc đơn 1 đêm dùng `PAW10` trả 400.
- Thành công trả 200, lưu trạng thái COMPLETED, `discount` và `finalAmount = totalPrice + totalFee - discount`. Các yêu cầu huỷ hay đổi lịch tiếp theo trả 409.
- Báo cáo yêu cầu một ngày lịch hợp lệ, thiếu hoặc sai ngày trả 400. Với mỗi loại chuồng, báo cáo số đã đặt BOOKED, số còn trống và tổng 4 chỗ. Với các đơn COMPLETED có ngày nhận bằng ngày báo cáo, trả số đơn, tổng giá gốc, tổng phí đổi, tổng giảm và tổng thực thu. Ngày trống có số đơn và doanh thu bằng 0, còn 4 chỗ mỗi loại.

## Vấn đề 4. Phản biện và bàn giao

Chỉ rõ vị trí, hậu quả thực tế và cách sửa của ba lỗi trong `sample-agent.diff`, ghi vào [phiếu nộp](submission.md). Phiếu cũng chứa đầu vào và kết quả chạy thật của cả ca thành công và lỗi biên. React phải thực hiện được các nghiệp vụ trên, dữ liệu còn sau khi tải lại, `npm run build` thành công và Console không có lỗi runtime.
