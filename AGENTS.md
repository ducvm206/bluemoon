# Blue Moon — hướng dẫn cho Codex

Đây là dự án quản lý chung cư. Trả lời bằng tiếng Việt trừ khi người dùng yêu cầu khác. Không cần lịch sử chat của máy trước để làm việc.

## Bắt đầu một phiên

1. Xem `git status --short --branch` và các thay đổi hiện có. Giữ nguyên phần việc chưa commit của người khác.
2. Đọc [bối cảnh](docs/PROJECT_CONTEXT.md) và [nhật ký](docs/DEVELOPMENT_LOG.md). Xem [README mục 9](README.md#9-chạy-dự-án-local) nếu cần chạy ứng dụng.
3. Đọc tài liệu phù hợp với yêu cầu. [Hợp đồng API](docs/FRONTEND_API.md) và [kế hoạch](docs/FRONTEND_PLAN.md) có cả nội dung lịch sử. Khi có khác biệt, đối chiếu controller, DTO, service, repository, schema và test hiện hành.
4. Nếu người dùng yêu cầu tiếp tục nhưng chưa nêu đầu việc, mô tả ngắn trạng thái thực tế, phân biệt việc đã xác minh với đề xuất còn mở. Không tự nhận mọi ô chưa đánh dấu là lỗi.

## Quy ước làm việc

- Backend Java Spring Boot ở `backend/src/main/java/com/ducvm/backend`. Phân quyền và xác nhận thanh toán phải thực thi ở backend. Dùng DTO cho dữ liệu vào/ra, service cho nghiệp vụ, repository cho truy vấn.
- Frontend React TypeScript ở `frontend/src`. Tận dụng API client, hooks, thành phần dùng chung, route guard và nhãn tiếng Việt. Dùng dữ liệu trả về từ server cho công nợ và trạng thái thanh toán.
- Ba file BAT gọi Windows PowerShell 5.1 từ thư mục gốc. Giữ script tương thích đường dẫn có khoảng trắng. Không ghi cứng đường dẫn, PID, mã giao dịch hay tài khoản Windows của máy trước.
- Dữ liệu cục bộ nằm trong `.bluemoon/`. Không chạy lại schema hoặc seed gốc trên DB hiện có. Không xóa dữ liệu, chạy `git clean -fdx`, thay thế mật khẩu hay tự xác nhận thanh toán để làm test qua. Xem [hướng dẫn database](docs/DATABASE_GUIDE.md).
- Giữ bí mật ngoài Git và báo cáo. Không in JWT, mật khẩu DB, khóa Stripe, chứng từ hoặc hội thoại cá nhân. Chỉ dùng Stripe Test cho kiểm thử theo [hướng dẫn Stripe](docs/STRIPE_GUIDE.md).

## Xác minh và bàn giao

Chọn các ca liên quan trong [hướng dẫn kiểm thử](docs/TESTING_GUIDE.md). Khi sửa seed, thử cả database trống và bổ sung hai lần trên dữ liệu thử. Khi sửa phân quyền, kiểm tra đúng vai trò và truy cập chéo bằng API. Phân biệt demo, tích hợp PostgreSQL và Stripe Test.

Ghi kết quả thực tế, giới hạn và thay đổi cần chuyển giao trong [nhật ký](docs/DEVELOPMENT_LOG.md) khi có thay đổi đáng kể. Cập nhật README nếu đổi cách chạy. Không ghi đè ghi chú cũ bằng kết quả chưa kiểm chứng.
