# Blue Moon — Quản lý chung cư

## 1. Công nghệ sử dụng

| Thành phần | Công nghệ và vai trò |
| --- | --- |
| Giao diện | React 19, TypeScript, Vite và Tailwind CSS. React Router điều hướng, TanStack Query quản lý dữ liệu từ API. |
| Máy chủ | Java, Spring Boot và Gradle. Spring Security xác thực bằng JWT. Spring Data JPA truy cập PostgreSQL. |
| Thanh toán | Stripe Checkout xử lý thanh toán trực tuyến. Stripe CLI chuyển webhook về máy khi thử nghiệm trên localhost. |

## 2. Luồng hoạt động

1. **Đăng nhập và phân quyền.** Admin quản lý tài khoản và xem tổng hợp. Quản lý phụ trách từng tòa. Cư dân xem thông tin các căn đang cư trú, nhận thông báo và gửi yêu cầu sửa chữa.
2. **Lập hóa đơn.** Quản lý cấu hình đơn giá, nhập chỉ số và tạo hóa đơn nháp cho một căn hoặc cả tòa. Mỗi căn có một hóa đơn mỗi tháng. Khi tạo nháp, hệ thống khóa chỉ số của kỳ đó. Quản lý kiểm tra rồi phát hành để cư dân thanh toán.
3. **Ghi nhận thanh toán.** Cư dân có thể trả một phần hoặc toàn bộ. Quản lý duyệt khoản thu thủ công. Với Stripe, máy chủ xác minh chữ ký webhook và cập nhật giao dịch khi nhận sự kiện thành công.
4. **Báo cáo.** Hệ thống tính doanh thu theo ngày thanh toán, theo dõi tình hình thu theo ngày lập hóa đơn và tổng hợp công nợ theo hạn trả.

## 3. Cách tính phí và công nợ

Hệ thống chọn đơn giá có hiệu lực trong kỳ. Mỗi dòng phí bằng số lượng nhân đơn giá, làm tròn đến hai chữ số thập phân. Phí nhập tay (`MANUAL`) được bỏ qua khi lập tự động.

| Khoản phí | Công thức | Ví dụ căn A101 |
| --- | --- | ---: |
| Quản lý theo diện tích | Diện tích × đơn giá/m² | 60 × 5.000 = 300.000 đ |
| Cố định theo căn | 1 × đơn giá | 1 × 50.000 = 50.000 đ |
| Điện theo mức sử dụng | (Chỉ số mới − chỉ số cũ) × đơn giá/kWh | (150 − 100) × 3.000 = 150.000 đ |
| **Tổng hóa đơn** | **Tổng các dòng phí − giảm giá** | **500.000 đ** |

- **Còn nợ** = Tổng hóa đơn − tổng tiền đã thanh toán thành công (`SUCCEEDED`).
- **Có thể trả thêm** = Còn nợ − tổng tiền đang xử lý (`PENDING`) hoặc chờ duyệt (`AWAITING_APPROVAL`).

Ví dụ, A101 đã trả thành công 200.000 đ và đang chờ duyệt 100.000 đ. Căn hộ vẫn còn nợ **300.000 đ** và có thể thanh toán thêm tối đa **200.000 đ**.
