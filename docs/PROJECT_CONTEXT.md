# Bối cảnh dự án Blue Moon

**Mục tiêu:** giúp ban quản lý theo dõi căn hộ, cư trú, thu phí và dịch vụ. Cư dân kiểm tra hóa đơn, thanh toán và gửi yêu cầu sửa chữa. Mỗi máy phát triển có database riêng.

## Tiếp tục trên thiết bị khác

Pull nhánh có đủ ba file BAT, `AGENTS.md`, `scripts/` và `database/`. Đọc [nhật ký bàn giao](DEVELOPMENT_LOG.md) rồi xem [mục 9 README](../README.md#9-chạy-dự-án-local). Chạy Setup lần đầu, Start khi làm việc, Stop trước khi cập nhật. Nếu chưa cần Stripe, dùng `Start-BlueMoon.bat -NoStripe`.

Có thể mở cuộc trò chuyện mới bằng yêu cầu sau.

> Đọc AGENTS.md, docs/PROJECT_CONTEXT.md và docs/DEVELOPMENT_LOG.md. Kiểm tra nhánh, thay đổi chưa commit và trạng thái dịch vụ. Tiếp tục đầu việc sau đây, giữ nguyên dữ liệu cục bộ và cho biết đã kiểm thử những gì.

Thay câu cuối bằng yêu cầu cụ thể. Git không chuyển phiên Codex, tài khoản Windows, dữ liệu PostgreSQL hay khóa Stripe giữa các máy.

## Bản đồ mã nguồn

| Phạm vi | Điểm vào |
| --- | --- |
| Route, điều hướng, phiên và vai trò | [App.tsx](../frontend/src/app/App.tsx), [session.ts](../frontend/src/app/session.ts) |
| API, lỗi, refresh token, cache | [api.ts](../frontend/src/services/api.ts), [data.ts](../frontend/src/hooks/data.ts) |
| Thành phần dùng chung | [Collection.tsx](../frontend/src/components/Collection.tsx), [Forms.tsx](../frontend/src/components/Forms.tsx), [ui.tsx](../frontend/src/components/ui.tsx) |
| Người A | [Tài khoản](../frontend/src/pages/admin/Users.tsx), [nhà và cư dân](../frontend/src/pages/manager/Property.tsx), [thông báo, sửa chữa, nhật ký](../frontend/src/pages/Support.tsx) |
| Người B | [Phí và chỉ số](../frontend/src/pages/manager/Fees.tsx), [hóa đơn và nợ](../frontend/src/features/invoices/Invoices.tsx), [thanh toán](../frontend/src/features/payments/Payments.tsx), [báo cáo](../frontend/src/pages/manager/Reports.tsx), [tổng quan](../frontend/src/pages/Dashboard.tsx) |
| Spring Boot | [Controller](../backend/src/main/java/com/ducvm/backend/controller), [DTO](../backend/src/main/java/com/ducvm/backend/dto), [service](../backend/src/main/java/com/ducvm/backend/service/impl), [repository](../backend/src/main/java/com/ducvm/backend/repository) |
| Cấu hình | [application.properties](../backend/src/main/resources/application.properties), [script dùng chung](../scripts/BlueMoon.Common.ps1), [.env.example](../.env.example) |

## Quy tắc nghiệp vụ cần giữ

- Admin quản trị tài khoản và xem tổng hợp. Manager bị giới hạn theo tòa ở các nghiệp vụ có phạm vi tòa. Chỉ Manager được duyệt hoặc từ chối thanh toán thủ công. Resident dùng liên kết cư trú đang hoạt động.
- Kỳ gửi API theo `YYYY-MM-01`. Đơn giá hiệu lực tính cả hai đầu. Phí FIXED dùng số lượng 1 hoặc diện tích với m²/m2. PER_UNIT dùng hiệu hai chỉ số. MANUAL bị bỏ qua khi lập tự động.
- Một hóa đơn mỗi căn và kỳ. Tạo nháp khóa sửa chỉ số. Điều chỉnh cần lý do. Khi xem lại, dùng các dòng đã lưu trên hóa đơn. Chọn đúng một trong hai ID căn hoặc tòa khi lập.
- Chỉ SUCCEEDED làm giảm nợ. PENDING và AWAITING_APPROVAL giữ chỗ. Số dư hiển thị có thể lớn hơn hạn mức tiếp nhận giao dịch mới.
- Báo cáo doanh thu theo ngày trả UTC, tình hình thu theo ngày lập, nợ theo số còn nợ hiện tại có hạn trả đến ngày chọn. Bảng, biểu đồ và tải xuống dùng cùng phản hồi CSV.
- `npm run demo` chỉ đọc [dữ liệu giả lập](../frontend/src/demo/preview.ts). Thêm seed PostgreSQL không làm thay đổi demo.

Xem [API](FRONTEND_API.md), [kế hoạch và giới hạn](FRONTEND_PLAN.md), [kiểm thử](TESTING_GUIDE.md), [database](DATABASE_GUIDE.md) và [Stripe](STRIPE_GUIDE.md).
