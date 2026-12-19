# API frontend theo kế hoạch 2 người

[Quay lại kế hoạch triển khai](FRONTEND_PLAN.md) · Hợp đồng backend tại mã nguồn `2d197a8`.

Tài liệu chia API theo **Người A** và **Người B**, khớp mục 2–3 của kế hoạch. Nhánh hiện tại chỉ giữ code phần A. Các API phần B có sẵn ở backend, frontend sẽ được Người B triển khai sau. Các dòng API mô tả khả năng của backend, không có nghĩa mọi endpoint đã có nút thao tác trong giao diện.

| Người phụ trách | Nhóm API | Trạng thái frontend |
| --- | --- | --- |
| Người A | Xác thực, tài khoản, tòa nhà, căn hộ, cư dân, mã mời, thông báo, sửa chữa và nhật ký | Có code, tiếp tục review và nghiệm thu. Kết thúc cư trú còn phụ thuộc B1 trong kế hoạch |
| Người B | Loại phí, đơn giá, chỉ số, hóa đơn, thanh toán, công nợ, báo cáo và cả hai dashboard | Chưa có trong bản frontend hiện tại |
| Người A giữ đầu mối, Người B sử dụng | API client, token, lỗi, phân trang, kiểu dùng chung và bộ chọn tòa/căn | Có nền tảng chung. Thay đổi file chung cần phối hợp theo kế hoạch |

**Người A/B** là người code frontend. Cột **Quyền** dùng tên vai trò **Admin**, **Manager**, **Resident** trong ứng dụng. **Cả ba** yêu cầu đăng nhập. Quyền backend quyết định khả năng truy cập, không phụ thuộc người code.

Đường dẫn API dưới đây tính từ `/api/v1`. Frontend hiện dùng `VITE_API_BASE_URL=http://localhost:8081/api/v1` trong [cấu hình mẫu](../frontend/.env.example). Chạy `npm run dev` để kết nối backend, `npm run demo` để xem dữ liệu mẫu chỉ đọc của phần A. Xem [hướng dẫn chạy](../frontend/README.md).

Manager bị giới hạn theo tòa được giao ở các tài nguyên có phạm vi tòa. Resident chỉ truy cập tài nguyên được liên kết hoặc thuộc về mình. Đối chiếu [controller](../backend/src/main/java/com/ducvm/backend/controller), [DTO đầu vào](../backend/src/main/java/com/ducvm/backend/dto/request), [DTO đầu ra](../backend/src/main/java/com/ducvm/backend/dto/response) và [enum](../backend/src/main/java/com/ducvm/backend/enums).

## 1. API client dùng chung do Người A phụ trách

- Gửi token bằng `Authorization: Bearer <accessToken>`. Request JSON dùng camelCase, gửi trực tiếp các trường. Bộ lọc GET nằm trên query string. Bỏ tham số chưa chọn. Chỉ tải chứng từ bằng FormData.
- Đọc `{ code, data }` cho cả HTTP 200, 201 và lỗi. Với lỗi, lấy `data.message` và `data.details` để gắn vào form, hỗ trợ cả lỗi chung. Phân biệt 400 dữ liệu sai, 401 phiên hoặc thông tin đăng nhập, 403 thiếu quyền, 404 không tìm thấy, 409 xung đột, 413 tệp quá lớn và lỗi dịch vụ.
- **Trang** trong bảng nghĩa là gửi `page` và `size` cùng bộ lọc ghi ở dòng đó. Bắt đầu từ `page=0&size=20`, giới hạn 1–100 mục. Đọc `data.items`, `page`, `size`, `totalElements`, `totalPages`. **Mảng** nghĩa là `data` đã là danh sách. Không lọc riêng trang hiện tại rồi coi là kết quả toàn bộ.
- UUID là chuỗi. Ngày dùng `YYYY-MM-DD`, kỳ tháng dùng `YYYY-MM-01`, thời điểm có múi giờ. Số tiền gửi dạng số VND, hiển thị theo `vi-VN`, giữ phần lẻ nếu có. Ưu tiên số liệu trả về từ backend. Dùng phép tính thập phân chính xác khi cộng số liệu báo cáo.
- Tách khóa truy vấn theo tài khoản, tài nguyên, bộ lọc và trang. Xóa dữ liệu phiên khi đăng xuất hoặc đổi người dùng. Khi có lỗi mạng ở thao tác ghi, kiểm tra kết quả đã lưu trước khi cho gửi lại.

## 2. Người A · Tài khoản và vận hành

Người A phụ trách cả màn hình quản lý và màn hình cư dân của các nhóm này. Các file chính gồm `app/`, `services/`, `types/`, `pages/auth/`, `pages/admin/`, `pages/manager/Property.tsx`, `pages/Support.tsx` và `features/residents/`.

### 2.1. Xác thực và tài khoản · M1

Các trang liên quan gồm `/login`, `/register`, `/account`, `/me/profile`, `/admin/users` và chi tiết tài khoản. Sau đăng nhập, Admin đến `/admin/users`, Manager đến `/manage/buildings`, Resident đến `/me/apartment`. Hàm điều hướng hiện tại là `landingPath` trong `app/session.ts`.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `POST /auth/register` | Công khai | `email, password, invitationCode, fullName`, tùy chọn `phone`. Trả CurrentUser, cần đăng nhập tiếp |
| `POST /auth/login` | Công khai | `email, password` → `tokenType, accessToken, refreshToken, expiresInSeconds` |
| `POST /auth/refresh` | Công khai | `refreshToken` → cặp token mới. Token làm mới cũ bị thu hồi |
| `POST /auth/logout` | Cả ba | Gửi cả Bearer và body `refreshToken` theo [SecurityConfig](../backend/src/main/java/com/ducvm/backend/config/SecurityConfig.java#L54) |
| `GET /auth/me` | Cả ba | CurrentUser gồm `id, email, fullName, role, status, emailVerifiedAt` |
| `POST /auth/change-password` | Cả ba | `currentPassword, newPassword`. Mật khẩu mới 8–128 ký tự như lúc đăng ký. Thành công thì đăng nhập lại |
| `GET /admin/users` | Admin | Trang tài khoản. Controller chỉ nhận phân trang, chưa lọc `role, status` |
| `POST /admin/users` | Admin | `email, password, fullName, phone, role` |
| `GET /admin/users/{id}` | Admin | Chi tiết tài khoản |
| `PUT /admin/users/{id}` | Admin | `fullName, phone, avatarUrl`. Chưa có thao tác đổi vai trò sau khi tạo |
| `PATCH /admin/users/{id}/status` | Admin | `status` nhận `ACTIVE`, `LOCKED`, `PENDING` |
| `DELETE /admin/users/{id}` | Admin | Xóa tài khoản theo ID người dùng |
| `DELETE /users/{id}` | Manager | Chỉ xóa tài khoản Resident trong phạm vi, dùng `resident.userId` |

**Phiên đăng nhập.** Khi nhiều yêu cầu cùng gặp 401 do hết phiên, chỉ cho một lần refresh chạy, thay cả hai token rồi thử lại yêu cầu bị từ chối tối đa một lần. Không lặp refresh khi đăng nhập hoặc làm mới thất bại. Đổi mật khẩu thu hồi các refresh token theo [AuthenticationServiceImpl](../backend/src/main/java/com/ducvm/backend/service/impl/AuthenticationServiceImpl.java#L149). Nếu không còn phiên hợp lệ, cho đăng nhập lại và quay về đường dẫn nội bộ được phép.

### 2.2. Tòa nhà, căn hộ, cư dân và mã mời · M2

Các trang liên quan gồm `/manage/buildings`, `/manage/apartments`, `/manage/residents` và `/me/apartment`. Một số thao tác chi tiết nằm trong modal của trang danh sách.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /buildings` | Admin, Manager | Trang tòa nhà. Chưa nhận `name, managerId` ở controller |
| `POST /buildings` | Admin, Manager | `name, address, description, managerId`. Manager được tự gán |
| `GET /buildings/{id}` | Admin, Manager | Chi tiết tòa, gồm `managerId, managerName` |
| `PUT /buildings/{id}` | Admin, Manager | Cùng form tạo, chỉ Admin chọn quản lý khác |
| `DELETE /buildings/{id}` | Admin, Manager | Xử lý xung đột nếu tòa còn căn hộ |
| `GET /apartments` | Cả ba | Trang, nhận `buildingId`. Resident chỉ thấy căn đang liên kết. Chưa lọc `status` |
| `POST /apartments` | Admin, Manager | `buildingId, apartmentNumber, floorNumber, areaSqm, status, description` |
| `GET /apartments/{id}` | Cả ba | Chi tiết căn, có tên tòa. Không kèm danh sách cư dân |
| `PUT /apartments/{id}` | Admin, Manager | Cùng form tạo. Trạng thái `AVAILABLE`, `OCCUPIED`, `MAINTENANCE` |
| `DELETE /apartments/{id}` | Admin, Manager | Nếu dữ liệu phụ thuộc ngăn xóa, giữ nguyên bản ghi và cho sửa trạng thái |
| `POST /invitations` | Admin, Manager | `apartmentId, relationship, primary, expiresAt` ở tương lai. Sao chép mã từ `data.code` |
| `GET /residents` | Admin, Manager | Trang hồ sơ. Chưa nhận `apartmentId, buildingId, name`. Manager chỉ thấy cư dân có liên kết đang hoạt động thuộc tòa mình |
| `POST /residents` | Admin, Manager | Tạo hồ sơ, lưu ID trả về để gắn căn. Xem các trường ở dưới bảng |
| `GET /residents/{id}` | Cả ba | Hồ sơ và lịch sử `apartments[]`. Resident chỉ xem bản thân |
| `PUT /residents/{id}` | Cả ba | Cập nhật hồ sơ. Admin và Manager cần giữ `userId` hiện có khi sửa thông tin khác. Resident dùng đường dẫn `/me` bên dưới |
| `GET /residents/me` | Resident | Lấy hồ sơ cư dân đăng nhập |
| `PUT /residents/me` | Resident | Cập nhật hồ sơ cá nhân, bỏ `userId`, vai trò và liên kết căn hộ |
| `DELETE /residents/{id}` | Admin, Manager | Xóa hồ sơ theo `resident.id`. Có liên kết đang hoạt động sẽ gặp 409. Khi hết liên kết, Manager có thể mất quyền truy cập |
| `POST /residents/{id}/apartments` | Admin, Manager | `apartmentId, relationship, primary, startDate` → ApartmentLink |
| `PATCH /residents/apartment-residencies/{linkId}/end` | Admin, Manager | `endDate` từ ngày bắt đầu trở đi. Đường dẫn có tiền tố `/residents`. Đang thiếu `linkId` ở phản hồi, xem B1 |

Form hồ sơ có `fullName` bắt buộc, các trường khác gồm `userId, phone, email, identityNumber, dateOfBirth, emergencyContactName, emergencyContactPhone`. Quan hệ cư trú nhận `OWNER`, `TENANT`, `FAMILY_MEMBER`, `OTHER`. Cờ đại diện `primary` tách biệt với quan hệ.

### 2.3. Thông báo · M2–M5

Trang `/notifications` dùng cho cả ba vai trò. Admin/Manager gửi thông báo bằng form trên trang này. Người A sở hữu API hộp thư, thao tác gửi và đánh dấu đã đọc.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /notifications` | Cả ba | Trang thông báo của người đăng nhập, mới nhất trước |
| `POST /notifications/{id}/read` | Cả ba | Không body, chỉ đánh dấu thông báo của mình. Đọc `read, readAt` |
| `POST /notifications` | Admin, Manager | `recipientUserIds, title, message, type` → mảng thông báo. Manager chỉ gửi cho tài khoản cư dân thuộc phạm vi |

### 2.4. Sửa chữa và nhật ký · M2–M5

Các trang liên quan gồm `/me/maintenance`, `/manage/maintenance` và `/manage/audit-logs`. Yêu cầu sửa chữa dùng các trạng thái `SUBMITTED`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`. Manager có thể tự nhận việc trong lúc chờ API nhân sự phù hợp.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /maintenance-requests` | Cả ba | Trang, lọc `buildingId, apartmentId, status`. Chưa lọc theo `priority` |
| `POST /maintenance-requests` | Resident | `apartmentId, title, description, priority`, tùy chọn `category`. Mức ưu tiên `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| `GET /maintenance-requests/{id}` | Cả ba | Resident chỉ xem yêu cầu mình tạo trong căn có quyền truy cập |
| `PATCH /maintenance-requests/{id}` | Admin, Manager | Bắt buộc `status`. Gửi kèm `assignedTo, resolutionNotes` hiện tại nếu muốn giữ hai trường này |
| `GET /audit-logs` | Admin, Manager | Trang, lọc `entityType, entityId, userId`. Backend luôn đặt `userId` bằng ID người đang đăng nhập khi là Manager |

Các giới hạn cần theo dõi của A gồm B1 về `linkId`, B6 về người cùng căn, gửi theo tòa và nhân sự. Đây là mã vấn đề ở mục 4 của kế hoạch.

## 3. Người B · Tính phí, thu tiền và đối soát

Các nhóm dưới đây là đầu việc tiếp theo của Người B. Route, menu, component và dữ liệu demo phần B đã được gỡ khỏi bản A, các URL giao diện này hiện trả 404. Người B sẽ bổ sung theo kế hoạch, gồm cả màn hình quản lý lẫn cư dân.

### 3.1. Loại phí, đơn giá và chỉ số · M2

Các trang dự kiến gồm `/manage/fees`, lịch sử đơn giá và `/manage/readings`. File phụ trách theo kế hoạch là `pages/manager/Fees.tsx`.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /fee-categories` | Admin, Manager | Mảng, nhận `activeOnly`. Có thể tìm tên trên toàn bộ mảng |
| `POST /fee-categories` | Admin, Manager | `name, description, calculationMethod, unit, active` |
| `GET /fee-categories/{id}` | Admin, Manager | Chi tiết loại phí |
| `PUT /fee-categories/{id}` | Admin, Manager | Cùng form tạo, giữ nguyên cờ hoạt động nếu bỏ `active` |
| `DELETE /fee-categories/{id}` | Admin, Manager | Ngừng áp dụng, trả về loại phí với `active=false` |
| `GET /fee-rates` | Admin, Manager | Mảng, bắt buộc `feeCategoryId`. Thêm `effectiveOn` hoặc `currentOnly=true` để lấy giá hiệu lực |
| `POST /fee-categories/{id}/rates` | Admin, Manager | `unitPrice` ≥ 0, `effectiveFrom`, tùy chọn `effectiveTo`. Tính cả hai đầu khoảng |
| `GET /utility-readings` | Admin, Manager | Mảng, bắt buộc `apartmentId, billingPeriod` |
| `POST /utility-readings` | Admin, Manager | `apartmentId, feeCategoryId, billingPeriod, previousReading, currentReading, notes` |
| `GET /utility-readings/{id}` | Admin, Manager | Có `consumption, recordedBy, recordedAt` |
| `PUT /utility-readings/{id}` | Admin, Manager | Gửi lại form chỉ số. [Dịch vụ](../backend/src/main/java/com/ducvm/backend/service/impl/UtilityReadingServiceImpl.java#L55) chặn sửa ngay khi có hóa đơn cho căn/kỳ |

[Cách lập hóa đơn](../backend/src/main/java/com/ducvm/backend/service/impl/InvoiceServiceImpl.java#L79) dùng `FIXED` với số lượng 1, riêng đơn vị `m2` hoặc `m²` thì lấy diện tích căn. `PER_UNIT` lấy mức tiêu thụ từ chỉ số. `MANUAL` bị bỏ qua khi lập tự động. Giá trị `METERED` trong ví dụ README không thuộc enum Java.

### 3.2. Hóa đơn và dashboard · M3–M5

Các trang dự kiến gồm `/manage/invoices`, `/manage/invoices/new`, chi tiết hóa đơn, `/me/invoices`, `/manage/dashboard` và `/me/dashboard`. File phụ trách là `features/invoices/` và `pages/Dashboard.tsx`.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /invoices` | Cả ba | Trang, lọc `apartmentId, buildingId, status, fromPeriod, toPeriod`. Một tháng thì gửi hai đầu kỳ bằng nhau |
| `GET /invoices/{id}` | Cả ba | Invoice gồm `items[], issueDate, dueDate, subtotal, discountAmount, totalAmount, paidAmount, remainingAmount, status` và thông tin căn/kỳ |
| `POST /invoices` | Admin, Manager | `apartmentId, billingPeriod` → một bản nháp. Trùng căn/kỳ trả 409 |
| `POST /invoices/generate` | Admin, Manager | `billingPeriod` kèm đúng một trong hai ID. `buildingId` → `generatedCount, invoices[]`, bỏ qua căn đã lập. `apartmentId` → một hóa đơn |
| `PATCH /invoices/{id}/adjust` | Admin, Manager | Chỉ nháp. Gửi `subtotal, discountAmount, reason` và tùy chọn `notes`. Giảm trừ từ 0 đến tạm tính. Các dòng phí cũ được giữ nguyên |
| `POST /invoices/{id}/issue` | Admin, Manager | Chỉ nháp, không body. Trả hóa đơn đã phát hành |
| `GET /dashboard/manager` | Admin, Manager | Bảy chỉ số và `currency`. `monthlyCollectionRate` đã là phần trăm. Không nhận bộ lọc tòa |
| `GET /dashboard/resident` | Resident | `apartments, currentInvoices, totalDue, unreadNotificationCount, currency`. Lấy thêm lịch sử thanh toán và thông báo bằng hai API riêng |

**Xem trước** bằng cách mở nháp đã lưu. Ghi rõ tác động trước khi bấm tạo vì thao tác này khóa sửa chỉ số. Hiển thị từng dòng theo `description, quantity, unitPrice, amount` đã lưu trên hóa đơn. Các trạng thái có thể thanh toán khi `remainingAmount > 0` gồm `ISSUED`, `PARTIALLY_PAID`, `OVERDUE`. Khóa thanh toán với `DRAFT`, `PAID`, `CANCELLED`.

### 3.3. Thanh toán · M4

Các trang dự kiến gồm `/me/invoices/:id/pay`, `/me/payments`, `/manage/payments`, `/payments/success` và `/payments/cancel`. File phụ trách là `features/payments/`. Webhook thuộc backend, Người B phối hợp kiểm thử tích hợp với người phụ trách backend.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /payments` | Admin, Manager | Trang, lọc `invoiceId, status`. Dùng `AWAITING_APPROVAL` cho hàng chờ duyệt |
| `GET /payments/my-history` | Resident | Trang lịch sử theo liên kết căn hộ. Chỉ nhận phân trang |
| `GET /payments/{id}` | Cả ba | Chi tiết giao dịch theo `paymentId`, kiểm tra phạm vi hóa đơn |
| `POST /payments/checkout-session` | Resident | `invoiceId, amount` → `paymentId, checkoutUrl, expiresAt`. Stripe cần số nguyên VND dương |
| `POST /payments/proof` | Resident | FormData với trường `file`, trả về metadata và `id` của tệp |
| `GET /payments/proof/{id}` | Cả ba | Metadata. Resident chỉ xem tệp của mình, Manager chỉ xem tệp gắn với giao dịch đúng phạm vi |
| `GET /payments/proof/{id}/content` | Cả ba | `fileName, mimeType, content`. Giải mã Base64 thành Blob để xem, thu hồi URL tạm khi đóng |
| `DELETE /payments/proof/{id}` | Resident | Chỉ gỡ bằng chứng của mình chưa gắn với thanh toán |
| `POST /payments/manual` | Resident | `invoiceId, amount, proofAttachmentId` → `AWAITING_APPROVAL`. DTO có `notes` nhưng controller chưa chuyển cho service |
| `POST /payments/{id}/approve` | Manager | Không body. Duyệt khoản `MANUAL` đang chờ tại tòa được giao → `SUCCEEDED` |
| `POST /payments/{id}/reject` | Manager | Bắt buộc `reason` → `REJECTED`. Phản hồi Payment hiện chưa trả lý do cho Resident |
| `POST /payments/stripe/webhook` | Stripe | Backend xử lý chữ ký và sự kiện. Frontend không gọi endpoint này |

#### Hai cách thanh toán

1. **Stripe thử nghiệm.** Lưu tạm `paymentId, invoiceId` theo tab và tài khoản trước khi đến `checkoutUrl`. Mặc định [StripeGatewayImpl](../backend/src/main/java/com/ducvm/backend/service/impl/StripeGatewayImpl.java#L38) trả về `/payments/success?session_id=…` hoặc `/payments/cancel`. Không có API tra theo `session_id`. Khi có phiên hợp lệ, dùng mã giao dịch đã lưu để kiểm tra qua API chi tiết, đối chiếu mã hóa đơn. Thiếu mã hoặc đổi tài khoản thì về lịch sử. Nếu còn `PENDING`, cho kiểm tra lại sau. Cả hai trang chỉ phản ánh kết quả backend.
2. **Thủ công.** Chọn một tệp PDF, JPEG, PNG hoặc WebP không rỗng. [Dịch vụ lưu chứng từ](../backend/src/main/java/com/ducvm/backend/service/impl/PaymentAttachmentServiceImpl.java#L27) giới hạn 10 MiB. Kiểm thử thêm giới hạn multipart của máy chủ. Tải xong mới gửi yêu cầu bằng ID tệp. Nếu bước gửi lỗi, giữ ID để thử lại sau khi kiểm tra tệp chưa bị dùng. Số tiền dương, tối đa hai chữ số thập phân.

**Đối soát.** Chỉ `SUCCEEDED` được cộng vào đã trả. Backend còn giữ chỗ cho `PENDING` và `AWAITING_APPROVAL` khi xét khoản mới. Giao dịch `FAILED`, `CANCELLED`, `REJECTED`, `REFUNDED` không tính vào đã trả. Không tự làm tròn tiền lẻ để gửi Stripe. Nếu số dư có phần lẻ, cho nhập số nguyên trong hạn mức hoặc chuyển sang phương thức thủ công.

### 3.4. Công nợ và báo cáo · M3–M5

Các trang dự kiến gồm `/manage/debts` và `/manage/reports`. Dùng chung kiểu hóa đơn với module hóa đơn. File phụ trách là `features/invoices/` và `pages/manager/Reports.tsx`.

| Phương thức và đường dẫn | Quyền | Dữ liệu và hành vi |
| --- | --- | --- |
| `GET /debts` | Admin, Manager | Trang **Invoice**, lọc `buildingId, apartmentId, status`. Đọc `remainingAmount` |
| `GET /debts/summary` | Admin, Manager | Nhận `buildingId, apartmentId` → `outstandingInvoiceCount, totalOutstanding, currency` |
| `GET /reports/revenue` | Admin, Manager | `from, to, buildingId`. Giao dịch thành công theo ngày trả, backend tính ranh giới ngày theo UTC |
| `GET /reports/collection` | Admin, Manager | `from, to, buildingId`. Chọn theo `issueDate`, có số đã trả hiện tại và trạng thái hóa đơn |
| `GET /reports/debts` | Admin, Manager | `asOfDate, buildingId`. Nợ hiện còn có `dueDate` trước hoặc bằng ngày chọn |

**Báo cáo.** Cả ba API yêu cầu Manager chọn `buildingId`, Admin có thể bỏ qua. Khoảng ngày phải có `from ≤ to`. Mỗi phản hồi chứa `data.fileName`, `data.contentType`, `data.content` dạng văn bản CSV. Dùng trình đọc CSV hỗ trợ dấu ngoặc kép, dấu phẩy và xuống dòng trong ô. Xuất tệp từ nội dung gốc. Kiểm tra dữ liệu biểu đồ và bảng theo cùng bộ lọc.

## 4. Điểm ghép giữa A và B

| Điểm ghép | Người A bàn giao | Người B thực hiện |
| --- | --- | --- |
| Phiên và quyền | API client, lấy `/auth/me`, refresh token, xử lý lỗi và phân quyền | Dùng client chung, phối hợp bổ sung route theo quyền |
| Dữ liệu tính phí | ID tòa/căn, diện tích và bộ chọn tòa → căn hộ | Gắn phí, giá và chỉ số vào đúng căn/kỳ trước khi lập hóa đơn |
| Dashboard cư dân | API thông báo, thao tác đánh dấu đã đọc và cơ chế làm mới truy vấn | Ghép `GET /dashboard/resident`, hộp thư và lịch sử thanh toán khi triển khai dashboard |
| Thông báo nghiệp vụ | Form gửi thủ công đến danh sách người nhận hợp lệ | Nối với luồng hóa đơn/thanh toán, phối hợp backend theo B7 |
| Thay đổi dữ liệu | Giữ đầu mối client, kiểu và component dùng chung | Bổ sung kiểu nghiệp vụ, làm mới truy vấn tài chính sau khi trạng thái đổi |
| Nghiệm thu | Review phần B và chạy luồng cư dân cùng B | Review phần A, đối soát hóa đơn, thanh toán, công nợ và CSV |

Các điểm B2–B4 thuộc Người B. B5 cần cả hai người kiểm tra phạm vi sau khi chuyển căn, B7 do Người B phối hợp Người A. Xem chi tiết và kịch bản nghiệm thu trong [kế hoạch](FRONTEND_PLAN.md).
