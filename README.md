# 🌙 Blue Moon Apartment Management System

<div align="center">

**Apartment management · Billing · Resident services**

*Tài liệu hướng dẫn phát triển Frontend, Backend, Database và phân chia công việc cho nhóm 6 thành viên.*

</div>

**Chạy nhanh trên Windows** · [Cài công cụ và xem tài khoản mẫu](#9-chạy-dự-án-local) → [Setup](Setup-BlueMoon.bat) → [Start](Start-BlueMoon.bat) → [Stop](Stop-BlueMoon.bat). Stripe là tùy chọn.

**Tiếp tục với Codex trên máy khác** · Đọc [AGENTS.md](AGENTS.md), [ngữ cảnh dự án](docs/PROJECT_CONTEXT.md) và [nhật ký phát triển](docs/DEVELOPMENT_LOG.md). Khi chạy thử, xem [kiểm thử](docs/TESTING_GUIDE.md), [PostgreSQL và pgAdmin](docs/DATABASE_GUIDE.md) và [Stripe](docs/STRIPE_GUIDE.md).

---

## 📌 Mục lục

- [🌙 Blue Moon Apartment Management System](#-blue-moon-apartment-management-system)
  - [📌 Mục lục](#-mục-lục)
  - [1. Tổng quan dự án](#1-tổng-quan-dự-án)
  - [2. Công nghệ đề xuất](#2-công-nghệ-đề-xuất)
  - [3. Vai trò và phân quyền (RBAC)](#3-vai-trò-và-phân-quyền-rbac)
    - [3.1. Ma trận quyền](#31-ma-trận-quyền)
    - [3.2. Quy tắc đăng ký tài khoản](#32-quy-tắc-đăng-ký-tài-khoản)
  - [4. Chức năng cần triển khai](#4-chức-năng-cần-triển-khai)
    - [4.1. ADMIN / User Management](#41-admin--user-management)
    - [4.2. MANAGER](#42-manager)
    - [4.3. RESIDENT](#43-resident)
  - [5. Database](#5-database)
    - [5.1. Các bảng theo SRS](#51-các-bảng-theo-srs)
    - [5.2. Quy tắc dữ liệu quan trọng](#52-quy-tắc-dữ-liệu-quan-trọng)
    - [5.3. Trạng thái đề xuất](#53-trạng-thái-đề-xuất)
  - [6. Stripe Checkout — chế độ miễn phí để phát triển](#6-stripe-checkout--chế-độ-miễn-phí-để-phát-triển)
    - [6.1. Phạm vi](#61-phạm-vi)
    - [6.2. Luồng thanh toán bắt buộc](#62-luồng-thanh-toán-bắt-buộc)
    - [6.3. Yêu cầu an toàn](#63-yêu-cầu-an-toàn)
    - [6.4. Biến môi trường Stripe](#64-biến-môi-trường-stripe)
  - [7. Backend API structure](#7-backend-api-structure)
  - [8. Cấu trúc thư mục](#8-cấu-trúc-thư-mục)
  - [9. Chạy dự án local](#9-chạy-dự-án-local)
    - [9.1. Clone và cấu hình](#91-clone-và-cấu-hình)
    - [9.2. Database và tài khoản mẫu](#92-database-và-tài-khoản-mẫu)
    - [9.3. Backend và cấu hình cục bộ](#93-backend-và-cấu-hình-cục-bộ)
    - [9.4. Frontend và kiểm tra trạng thái](#94-frontend-và-kiểm-tra-trạng-thái)
    - [9.5. Stripe webhook local](#95-stripe-webhook-local)
  - [10. Phân chia công việc cho 6 thành viên](#10-phân-chia-công-việc-cho-6-thành-viên)
    - [Nguyên tắc chia](#nguyên-tắc-chia)
    - [10.1. Bảng phân công](#101-bảng-phân-công)
    - [10.2. Cân bằng khối lượng](#102-cân-bằng-khối-lượng)
    - [10.3. Phân công review chéo](#103-phân-công-review-chéo)
  - [11. Kế hoạch phát triển theo giai đoạn](#11-kế-hoạch-phát-triển-theo-giai-đoạn)
  - [12. Quy ước Git và code review](#12-quy-ước-git-và-code-review)
    - [Branch](#branch)
    - [Commit convention](#commit-convention)
    - [Coding rules](#coding-rules)
  - [13. Definition of Done](#13-definition-of-done)
  - [14. Kiểm thử nghiệm thu tối thiểu](#14-kiểm-thử-nghiệm-thu-tối-thiểu)
  - [15. Tài liệu tham khảo kỹ thuật](#15-tài-liệu-tham-khảo-kỹ-thuật)
  - [16. Các quyết định đã chốt](#16-các-quyết-định-đã-chốt)
  - [17. Quy tắc định dạng Request và Response](#17-quy-tắc-định-dạng-request-và-response)
  - [18. Hợp đồng Request và Response của API](#18-hợp-đồng-request-và-response-của-api)

---

## 1. Tổng quan dự án

Blue Moon là hệ thống web quản lý chung cư và thu phí. Hệ thống có ba
vai trò:

- **ADMIN**: quản trị tài khoản và phân quyền hệ thống.
- **MANAGER**: quản lý tòa nhà, căn hộ, cư dân, phí, chỉ số điện/nước,
  hóa đơn, thanh toán, công nợ, thông báo, yêu cầu sửa chữa và báo cáo.
- **RESIDENT**: xem căn hộ, xem hóa đơn, thanh toán, xem lịch sử thanh
  toán, nhận thông báo, gửi yêu cầu sửa chữa và cập nhật hồ sơ.

Phạm vi chức năng bám theo SRS `Bluemoon.docx`, gồm UC-01 đến UC-08 và
các module được liệt kê trong SRS. Các phần bổ sung cần thiết để triển
khai thực tế (API, bảo mật, webhook, validation, logging, test) được ghi
rõ là yêu cầu kỹ thuật.

## 2. Công nghệ đề xuất

| Layer             | Công nghệ                                                                  |
| :---------------- | :--------------------------------------------------------------------------- |
| Frontend          | React, Vite, TypeScript                                                      |
| UI                | Tailwind CSS, shadcn/ui hoặc bộ component thống nhất của nhóm          |
| Routing           | React Router                                                                 |
| Server state      | TanStack Query                                                               |
| Form & validation | React Hook Form + Zod                                                        |
| Backend           | Java Spring Boot                                                             |
| ORM               | Spring Data JPA / Hibernate                                                               |
| Schema            | schema.sql                                                                      |
| Database          | PostgreSQL                                                                   |
| Authentication    | JWT access token + refresh token, password hashing bằng Argon2 hoặc bcrypt |
| Payment           | Stripe Checkout (sandbox/test mode trong giai đoạn phát triển)           |
| API documentation | docs/FRONTEND_API.md                                                      |
| Testing           | JUnit, Vitest, React Testing Library, Playwright                                       |
| Local environment | Windows BAT / PowerShell                                                               |
| Code quality      | Java Compiler, JUnit, ESLint, Prettier                                       |

**Nguyên tắc:** Frontend không truy cập Database trực tiếp. Mọi thao tác
dữ liệu đi qua Backend API. Không lưu secret key trong frontend hoặc
commit vào Git.

## 3. Vai trò và phân quyền (RBAC)

### 3.1. Ma trận quyền

| Module                                    |   ADMIN   |             MANAGER             |                        RESIDENT                        |
| :---------------------------------------- | :-------: | :-----------------------------: | :----------------------------------------------------: |
| Đăng nhập                              |    ✓    |               ✓               |                           ✓                           |
| Quản lý tài khoản và vai trò        |    ✓    |    Theo quyền được cấp    |                           ✗                           |
| Quản lý tòa nhà/căn hộ/cư dân     |    ✓    |               ✓               |         Chỉ xem dữ liệu được liên kết         |
| Quản lý loại phí/đơn giá           |    ✓    |               ✓               |                           ✗                           |
| Nhập chỉ số điện/nước              |    ✓    |               ✓               |                           ✗                           |
| Tạo/phát hành/điều chỉnh hóa đơn |    ✓    |               ✓               |                           ✗                           |
| Xem hóa đơn                            |    ✓    |               ✓               |       Chỉ hóa đơn thuộc căn hộ của mình       |
| Thanh toán hóa đơn                    |    ✗    |   Duyệt thanh toán thủ công   |                           ✓                           |
| Lịch sử thanh toán                     |    ✓    |               ✓               | Chỉ giao dịch của mình/căn hộ được liên kết |
| Quản lý công nợ/báo cáo             |    ✓    |               ✓               |                           ✗                           |
| Thông báo                               | Quản lý |       Gửi và quản lý       |               Xem thông báo của mình               |
| Yêu cầu sửa chữa                      | Quản lý |       Tiếp nhận/xử lý       |           Tạo và xem yêu cầu của mình           |
| Audit log                                 |    ✓    |    Theo quyền được cấp    |                           ✗                           |

Quyền ở Backend là nguồn quyết định cuối cùng. Ẩn nút trên giao diện
**không thay thế** kiểm tra quyền ở API.

### 3.2. Quy tắc đăng ký tài khoản

SRS xác định ba actor đăng nhập là Admin, Manager và Resident; chưa mô
tả chi tiết quy trình đăng ký. Để tránh người lạ tự tạo tài khoản quản
trị, nhóm triển khai theo quy tắc:

1. **Không có public sign-up cho ADMIN hoặc MANAGER.**
2. ADMIN được tạo ban đầu bằng seed/bootstrap command; các tài khoản
   ADMIN/MANAGER khác do ADMIN tạo.
3. RESIDENT có thể đăng ký bằng email và mật khẩu kèm mã mời/mã căn hộ
   do Ban quản lý cấp. Tài khoản chỉ được liên kết với căn hộ sau khi
   thông tin/mã mời hợp lệ.
4. Client không được tự gửi `role=ADMIN` hoặc `role=MANAGER` để nâng
   quyền. Backend tự gán role hợp lệ.
5. Manager có thể xóa tài khoản Resident trong phạm vi quản lý được
   phân quyền; các tài khoản khác chỉ được xóa khi Manager có quyền
   tương ứng. Thao tác xóa phải được ghi vào audit log.

Các endpoint auth dự kiến:

- `POST /api/v1/auth/register` — đăng ký RESIDENT theo invitation
  policy.
- `POST /api/v1/auth/login` — đăng nhập bằng email/password.
- `POST /api/v1/auth/refresh` — cấp access token mới.
- `POST /api/v1/auth/logout` — thu hồi refresh token.
- `GET /api/v1/auth/me` — thông tin tài khoản và role hiện tại.
- `POST /api/v1/auth/change-password` — đổi mật khẩu.
- `POST /api/v1/admin/users` — ADMIN tạo tài khoản; role được kiểm tra ở
  server.
- `PATCH /api/v1/admin/users/{id}/status` — khóa/mở tài khoản.
- `DELETE /api/v1/users/{id}` — MANAGER xóa tài khoản RESIDENT trong
  phạm vi tòa nhà được giao; ADMIN dùng `/api/v1/admin/users/{id}`.
- `POST /api/v1/invitations` — ADMIN/MANAGER tạo mã mời một lần cho căn hộ.

## 4. Chức năng cần triển khai

### 4.1. ADMIN / User Management

- Tạo, xem, cập nhật, khóa/mở tài khoản.
- Gán vai trò ADMIN, MANAGER, RESIDENT theo chính sách.
- Không cho người dùng tự thay đổi role.
- Ghi nhận thao tác quan trọng vào `audit_logs`.

### 4.2. MANAGER

1. **Dashboard**
   - Tổng số căn hộ, số căn hộ đang có người ở, tổng số cư dân.
   - Doanh thu tháng, tổng công nợ, số hóa đơn chưa thanh toán, tỷ lệ
     thu phí tháng.
2. **Building Management**
   - CRUD tòa nhà, tầng/căn hộ theo mô hình SRS.
   - Quản lý trạng thái căn hộ và diện tích.
3. **Resident Management**
   - CRUD hồ sơ cư dân.
   - Liên kết cư dân với căn hộ, vai trò chủ hộ/người thuê/thành viên.
   - Lưu lịch sử cư trú, ngày bắt đầu/kết thúc.
4. **Fee Management**
   - CRUD loại phí và lịch sử đơn giá.
   - Hỗ trợ cách tính theo diện tích, số lượng cố định và mức tiêu thụ.
   - Không ghi đè đơn giá lịch sử đã được dùng cho hóa đơn.
5. **Utility Management**
   - Nhập, sửa trước khi phát hành hóa đơn và tra cứu chỉ số điện/nước.
   - Lưu chỉ số trước, chỉ số hiện tại, mức tiêu thụ và kỳ tính phí.
   - Không cho chỉ số hiện tại nhỏ hơn chỉ số trước, trừ khi có nghiệp
     vụ điều chỉnh được phê duyệt.
6. **Invoice Management**
   - Tạo hóa đơn theo kỳ và theo tòa nhà/căn hộ.
   - Tính các khoản phí, tạo invoice items, xem trước và phát hành.
   - Chặn hóa đơn trùng cho cùng căn hộ/kỳ.
   - Điều chỉnh bằng quy trình có audit trail; không xóa hóa đơn đã
     phát hành tùy tiện.
7. **Payment Management**
   - Tra cứu giao dịch.
   - Duyệt hoặc từ chối yêu cầu thanh toán thủ công của Resident. Chỉ
     khoản được Manager duyệt mới làm giảm số dư còn lại của hóa đơn.
   - Mỗi yêu cầu thanh toán thủ công bắt buộc có tệp đính kèm làm bằng
     chứng; Manager xem bằng chứng trước khi duyệt.
   - Giao dịch Stripe được xác nhận qua webhook đã xác thực, không dựa
     vào trang success của Frontend. Mỗi lần thanh toán không vượt quá
     số dư còn lại của hóa đơn.
8. **Debt Management**
   - Lọc theo kỳ, tòa nhà, căn hộ, trạng thái.
   - Hiển thị số tiền còn nợ và hóa đơn quá hạn.
   - Công nợ = tổng tiền hóa đơn − tổng thanh toán thành công/đã xác
     nhận.
9. **Notification Management**
   - Gửi thông báo đến cư dân hoặc nhóm cư dân theo căn hộ/tòa nhà.
   - Theo dõi trạng thái đã đọc.
10. **Maintenance Management**
    - Tiếp nhận yêu cầu sửa chữa/phản ánh.
    - Cập nhật trạng thái, nội dung xử lý và người phụ trách.
11. **Reports**
    - Báo cáo doanh thu thực thu.
    - Báo cáo tình hình thu phí.
    - Báo cáo công nợ.
    - Lọc khoảng thời gian; hiển thị biểu đồ/bảng; xuất CSV.

### 4.3. RESIDENT

- Dashboard: căn hộ đang ở, hóa đơn hiện tại, số tiền cần trả, hóa đơn
  chưa thanh toán, lịch sử thanh toán gần đây, thông báo mới.
- My Apartment: xem thông tin căn hộ và cư dân liên quan.
- My Invoices / Invoice Details: xem danh sách, chi tiết khoản phí, hạn
  thanh toán và trạng thái.
- Payment: thanh toán hóa đơn qua Stripe Checkout (test mode) hoặc gửi
  yêu cầu thanh toán thủ công kèm bằng chứng. Cư dân có thể thanh toán
  nhiều lần nhưng mỗi lần không vượt quá số dư còn lại; thanh toán thủ
  công chỉ được tính sau khi Manager duyệt.
- Payment History: xem giao dịch của bản thân/căn hộ được liên kết.
- Notifications: xem và đánh dấu đã đọc thông báo.
- Maintenance Request: tạo và theo dõi yêu cầu sửa chữa.
- Profile: cập nhật thông tin được phép; không được tự sửa role hoặc
  liên kết căn hộ.

## 5. Database

### 5.1. Các bảng theo SRS

Giữ các bảng nghiệp vụ cốt lõi sau:

| Nhóm                      | Bảng                                                                                       |
| :------------------------- | :------------------------------------------------------------------------------------------ |
| Tài khoản và căn hộ   | `users`, `roles`, `buildings`, `apartments`, `residents`, `apartment_residents` |
| Phí và chỉ số          | `fee_categories`, `fee_rates`, `utility_readings`                                     |
| Hóa đơn và thanh toán | `invoices`, `invoice_items`, `payments`, `payment_attachments`                     |
| Hỗ trợ                   | `notifications`, `maintenance_requests`, `audit_logs`                                 |

Tổng cộng 15 bảng nghiệp vụ theo danh sách trong SRS. Bổ sung
`payment_attachments` để lưu metadata bằng chứng thanh toán thủ công và
các bảng kỹ thuật như `refresh_tokens`, `stripe_webhook_events` và
`invitation_codes` để hỗ trợ xác thực, xử lý webhook và mã mời Resident
được liên kết với căn hộ, có hạn dùng và chỉ sử dụng một lần.

`invitation_codes` nên giữ thành bảng riêng: mỗi mã có thể gắn với một
căn hộ, quan hệ cư dân, người tạo, thời hạn và trạng thái đã sử dụng.
Thiết kế này cho phép nhiều mã còn hiệu lực trên cùng căn hộ, tra cứu mã
duy nhất và khóa bản ghi khi đăng ký để ngăn hai request dùng cùng mã.
Token ký số tự chứa có thể bỏ lưu mã trong database, nhưng không thể bảo
đảm chỉ dùng một lần nếu không lưu trạng thái đã dùng ở database hoặc
cache. Lưu danh sách mã trong cột JSON của căn hộ tránh thêm bảng nhưng
làm truy vấn, ràng buộc duy nhất và cập nhật đồng thời phức tạp hơn.

### 5.2. Quy tắc dữ liệu quan trọng

- PK/FK phải được khai báo bằng migration; không chỉ dựa vào logic
  Frontend.
- Tiền dùng `NUMERIC(15,2)` hoặc kiểu chính xác phù hợp, không dùng
  FLOAT.
- Đơn vị tiền tệ của hệ thống là VND.
- `users.password` chỉ lưu password hash.
- `residents.user_id` UNIQUE nếu mỗi hồ sơ cư dân liên kết tối đa một
  tài khoản.
- `invoices` nên có UNIQUE (`apartment_id`, `billing_period`) nếu một
  căn hộ chỉ có một hóa đơn tổng/kỳ.
- `utility_readings` nên có UNIQUE (`apartment_id`, `fee_category_id`,
  `billing_period`).
- `invoice_items` lưu snapshot `description`, `quantity`, `unit_price`,
  `amount` tại thời điểm lập hóa đơn.
- `payments` cho phép nhiều giao dịch trên một hóa đơn.
- Số tiền của mỗi giao dịch không được vượt quá số dư hóa đơn tại thời
  điểm tạo thanh toán.
- `payments` lưu phương thức thanh toán (`STRIPE` hoặc `MANUAL`) và
  trạng thái duyệt. Thanh toán thủ công phải ở trạng thái chờ duyệt cho
  đến khi Manager duyệt hoặc từ chối.
- `payment_attachments` lưu metadata tệp bằng chứng (ví dụ storage key,
  tên tệp, MIME type, kích thước, người tải lên, thời điểm tải lên).
  `payments.proof_attachment_id` tham chiếu tới tệp; CHECK constraint
  yêu cầu giá trị này cho mọi payment `MANUAL`. File được lưu trong
  storage, DB lưu metadata và tham chiếu. Payment chưa có bằng chứng
  không được tạo/gửi duyệt.
- Khi Manager duyệt, Backend kiểm tra lại số dư hóa đơn và chỉ khi duyệt
  thành công mới tính payment vào số đã thanh toán. Payment bị từ chối
  không làm giảm số dư.
- Chỉ payment có trạng thái thành công/đã xác nhận mới được tính vào số
  tiền đã thanh toán.
- Không xóa payment thành công; nếu cần hoàn/đảo giao dịch phải có bản
  ghi và audit trail.
- Không lưu số thẻ hoặc thông tin nhạy cảm thẻ thanh toán trong Database
  Blue Moon.

### 5.3. Trạng thái đề xuất

| Entity              | Giá trị gợi ý                                                               |
| :------------------ | :------------------------------------------------------------------------------ |
| User                | `ACTIVE`, `LOCKED`, `PENDING`                                             |
| Apartment           | `AVAILABLE`, `OCCUPIED`, `MAINTENANCE`                                    |
| Invoice             | `DRAFT`, `ISSUED`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED` |
| Payment             | `PENDING`, `AWAITING_APPROVAL`, `SUCCEEDED`, `REJECTED`, `FAILED`, `CANCELLED`, `REFUNDED` |
| Maintenance request | `SUBMITTED`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`                      |

Tên trạng thái phải được nhóm thống nhất và dùng đồng nhất ở DB, API,
FE.

## 6. Stripe Checkout — chế độ miễn phí để phát triển

### 6.1. Phạm vi

Dùng **Stripe Checkout trong sandbox/test mode** để demo thanh toán mà
không thu tiền thật. Stripe không thu phí xử lý giao dịch test vì đây
không phải giao dịch live; giao dịch thật sẽ chịu phí theo quốc
gia/phương thức thanh toán và biểu phí Stripe.

**Lưu ý quan trọng cho nhóm ở Việt Nam:** Việt Nam hiện không nằm trong
danh sách quốc gia Stripe Payments hỗ trợ đăng ký tài khoản doanh nghiệp
trực tiếp. Vì vậy, nhóm có thể phát triển/tích hợp bằng sandbox/test
credentials phù hợp để làm demo kỹ thuật, nhưng không được mặc định rằng
có thể bật live payment bằng một tài khoản doanh nghiệp Việt Nam. Muốn
nhận tiền thật cần đáp ứng điều kiện quốc gia/doanh nghiệp được Stripe
hỗ trợ. Kiểm tra lại danh sách chính thức trước khi triển khai live.

### 6.2. Luồng thanh toán bắt buộc

1. Resident đăng nhập và mở hóa đơn còn số dư.
2. Frontend gọi `POST /api/v1/payments/checkout-session` với
   `invoice_id` và số tiền muốn thanh toán.
3. Backend xác thực Resident được phép thanh toán hóa đơn đó.
4. Backend tự lấy số tiền còn nợ từ Database; nếu Frontend gửi số tiền
   muốn trả thì Backend xác thực số tiền dương và không vượt quá số dư.
5. Backend tạo Stripe Checkout Session với metadata gồm `invoice_id`,
   `payment_id` nội bộ và user reference phù hợp.
6. Backend lưu payment ở trạng thái `PENDING` cùng `stripe_session_id`,
   trả `checkout_url`.
7. Frontend chuyển hướng người dùng sang Stripe Checkout.
8. Stripe gửi webhook đến `POST /api/v1/payments/stripe/webhook`.
9. Backend xác minh chữ ký webhook bằng `STRIPE_WEBHOOK_SECRET`, kiểm
   tra event chưa xử lý, đối chiếu session/amount/currency/invoice.
10. Khi nhận event thanh toán thành công phù hợp
    (`checkout.session.completed`; bổ sung event async nếu bật phương
    thức thanh toán bất đồng bộ), Backend cập nhật payment `SUCCEEDED`,
    tính lại invoice status và ghi audit log.
11. Frontend success page chỉ hiển thị trạng thái; **không tự đánh dấu
    hóa đơn đã thanh toán**.
12. Nếu session hết hạn/thất bại/hủy, lưu trạng thái tương ứng và cho
    phép tạo session mới.

### 6.3. Yêu cầu an toàn

- Chỉ Backend giữ `STRIPE_SECRET_KEY`.
- Webhook phải xác minh chữ ký trên raw request body.
- Xử lý webhook idempotent: một Stripe event không được áp dụng hai lần.
- Không tin `success_url` như bằng chứng thanh toán.
- Kiểm tra hóa đơn chưa được thanh toán hết trước khi tạo Checkout
  Session.
- Dùng idempotency key khi tạo session nếu phù hợp.
- Không log secret key, webhook secret hoặc dữ liệu thẻ.
- Tách test keys và live keys; giai đoạn đồ án chỉ bật test mode.

### 6.4. Biến môi trường Stripe

```env
STRIPE_SECRET_KEY=sk_test_replace_me
STRIPE_SUCCESS_URL=http://127.0.0.1:5181/payments/success
STRIPE_WEBHOOK_SECRET=whsec_replace_me
STRIPE_CANCEL_URL=http://127.0.0.1:5181/payments/cancel
CORS_ALLOWED_ORIGINS=http://127.0.0.1:5181
```

Hệ thống dùng VND cho hóa đơn và thanh toán. Cấu hình Stripe Checkout
cũng dùng VND; không tự ý quy đổi hoặc gửi số tiền VND dưới dạng currency
khác.

## 7. Backend API structure

Base URL: `/api/v1`. Dùng REST, JSON, pagination, filtering, validation
và response format thống nhất.

| Resource        | Endpoint chính                                                                                 | Quyền                              |
| :-------------- | :---------------------------------------------------------------------------------------------- | :---------------------------------- |
| Auth            | `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/me`          | Public/Authenticated                |
| Users           | `/admin/users`, `/admin/users/{id}`, `/users/{id}`                                           | ADMIN; MANAGER xóa Resident theo phạm vi |
| Invitations     | `/invitations`                                                                               | ADMIN, MANAGER theo tòa nhà         |
| Buildings       | `/buildings`                                                                                  | ADMIN, MANAGER                      |
| Apartments      | `/apartments`                                                                                 | ADMIN, MANAGER                      |
| Residents       | `/residents`                                                                                  | ADMIN, MANAGER                      |
| Fees            | `/fee-categories`, `/fee-rates`                                                             | ADMIN, MANAGER                      |
| Utilities       | `/utility-readings`                                                                           | ADMIN, MANAGER                      |
| Invoices        | `/invoices`, `/invoices/{id}`, `/invoices/generate`                                       | ADMIN, MANAGER; Resident read-own   |
| Payments        | `/payments`, `/payments/{id}`, `/payments/checkout-session`, `/payments/stripe/webhook` | Role-based; webhook signature       |
| Manual payments | `/payments/manual`, `/payments/{id}/approve`, `/payments/{id}/reject` | Resident submit with proof; authorized Manager review |
| Payment history | `/payments/my-history`                                                                        | RESIDENT own                        |
| Debts           | `/debts`, `/debts/summary`                                                                  | ADMIN, MANAGER                      |
| Notifications   | `/notifications`, `/notifications/{id}/read`                                                | Manager send; user read-own         |
| Maintenance     | `/maintenance-requests`                                                                       | Resident create/own; Manager manage |
| Reports         | `/reports/revenue`, `/reports/collection`, `/reports/debts`                               | ADMIN, MANAGER                      |
| Dashboard       | `/dashboard/manager`, `/dashboard/resident`                                                 | Role-based                          |
| Audit logs      | `/audit-logs`                                                                                 | ADMIN, authorized MANAGER           |

Endpoint names có thể điều chỉnh khi code, nhưng phải cập nhật OpenAPI
và tài liệu API trước khi tích hợp FE.

## 8. Cấu trúc thư mục

```text
bluemoon/
├── Setup-BlueMoon.bat          Cài thư viện, tạo dữ liệu lần đầu, build JAR
├── Start-BlueMoon.bat          Chạy các dịch vụ
├── Stop-BlueMoon.bat           Dừng các dịch vụ
├── scripts/                    PowerShell cho ba file BAT
├── .env.example                Cấu hình đường dẫn tùy chọn
├── schema.sql                  Cấu trúc PostgreSQL
├── database/seed.sql           Dữ liệu mẫu dành cho database mới
├── backend/                    Spring Boot, Gradle Wrapper
├── frontend/                   React, TypeScript, Vite
└── docs/                       Kế hoạch và bảng API
```

## 9. Chạy dự án local

### 9.1. Clone và cấu hình

Dành cho Windows 10/11, Windows PowerShell 5.1 và CMD. Chạy dưới cùng một tài khoản Windows thông thường. Cần Internet cho lần tải thư viện đầu tiên. Cài sẵn các công cụ sau.

| Công cụ | Yêu cầu |
| --- | --- |
| [Git](https://git-scm.com/download/win) | Clone và pull source |
| [JDK](https://adoptium.net/) | JDK 17–25, khuyến nghị 17 hoặc 21. Dùng Gradle Wrapper đi kèm |
| [Node.js](https://nodejs.org/) | 22.12 trở lên, khuyến nghị 24 LTS kèm npm |
| [PostgreSQL](https://www.postgresql.org/download/windows/) | Bản đầy đủ 14 trở lên, có server, psql, pg_ctl, initdb, btree_gist và pgcrypto. Dùng đúng phiên bản chính cũ nếu đã có dữ liệu |
| [Stripe CLI](https://docs.stripe.com/cli/install) | Chỉ cần khi thử Stripe Checkout |

**Lần đầu trên máy mới** mở CMD và chạy từng dòng sau khi các thay đổi đã được đẩy lên nhánh bạn dùng.

```cmd
git clone https://github.com/ducvm206/bluemoon.git
cd bluemoon
Setup-BlueMoon.bat
Start-BlueMoon.bat
```

Sau khi vào thư mục repo, chuyển sang nhánh nhóm đã chia sẻ có đủ ba file BAT. Có thể nhấp đúp từng file BAT trong Explorer. Đợi Setup báo thành công trước khi Start.

**Mỗi ngày** mở [Start-BlueMoon.bat](Start-BlueMoon.bat). Trang [Blue Moon](http://127.0.0.1:5181) tự mở khi API sẵn sàng. Giữ cửa sổ dịch vụ mở. Khi đã kết thúc giao dịch, chạy [Stop-BlueMoon.bat](Stop-BlueMoon.bat).

**Cập nhật sau khi nhóm thay đổi code** chạy tại thư mục gốc, đợi từng lệnh thành công.

```cmd
Stop-BlueMoon.bat
git pull --ff-only
Setup-BlueMoon.bat
Start-BlueMoon.bat
```

Setup lấy thư viện bằng `npm ci` khi cần và build lại JAR. Setup không tự chạy lại schema hoặc seed cho database có sẵn. Nếu thay đổi cấu trúc bảng, xem hướng dẫn migration của thay đổi đó trước khi Start.

### 9.2. Database và tài khoản mẫu

Script tạo PostgreSQL riêng trên `127.0.0.1:55481`, database `postgres`, user `it`. Không cần tạo database trong pgAdmin. PostgreSQL hệ thống ở cổng 5432 không bị dừng hay thay đổi.

- Máy mới chạy [schema.sql](schema.sql) và [database/seed.sql](database/seed.sql) một lần qua psql để tạo 15 tài khoản, gồm 12 cư dân cho 12 căn. Lệnh `\ir` trong seed cần psql. Chỉ A101 và B101 có chỉ số điện 100–150 kWh, đơn giá quản lý 5.000 đ/m², phí cố định 50.000 đ và điện 3.000 đ/kWh. A101 có hóa đơn đã phát hành 500.000 đ, B101 có bản nháp cùng số tiền cho tháng khởi tạo. Đơn giá mẫu có hiệu lực 12 tháng.
- Máy đã dùng script cũ cần tắt dự án trước khi chạy Setup lần đầu. Nếu có `backend/build/it`, Setup sao chép database, mật khẩu và chứng từ sang `.bluemoon/data` rồi kiểm tra. Bản gốc được giữ nguyên. **Không chạy Gradle clean trước khi chuyển xong.**
- Khi đã có `.bluemoon/data`, mọi lần Setup sau dùng dữ liệu tại đó. Dùng `.bluemoon/data/pw` để kết nối pgAdmin. Mật khẩu database riêng cho máy, khác mật khẩu đăng nhập ứng dụng.

| Vai trò | Email trên máy mới |
| --- | --- |
| Admin | `admin@example.test` |
| Manager tòa A, B | `ma@example.test`, `mb@example.test` |
| Cư dân A101, B101 | `ra@example.test`, `rb@example.test` |
| Cư dân A102–A106 | `ra102@example.test` đến `ra106@example.test` |
| Cư dân B102–B106 | `rb102@example.test` đến `rb106@example.test` |

Mật khẩu mẫu **`MoonTest!2026`** chỉ dùng thử trên localhost. Máy đã có dữ liệu giữ nguyên tài khoản và mật khẩu cũ.

**Máy đã có database** có thể [bổ sung 10 cư dân](docs/DATABASE_GUIDE.md#bổ-sung-10-cư-dân) mà vẫn giữ hóa đơn và giao dịch cũ. Chạy lần lượt trong CMD tại thư mục dự án, đợi từng lệnh thành công trước khi tiếp tục.

```bat
Stop-BlueMoon.bat
Setup-BlueMoon.bat -AddResidents
Start-BlueMoon.bat
```

**Sao lưu** bằng cách dừng dự án, sao chép toàn bộ `.bluemoon/data` ra ngoài repo và bảo vệ bản sao vì có dữ liệu cá nhân, mật khẩu và chứng từ. Git bỏ qua `.bluemoon/` và `.env`. Không dùng `git clean -fdx` hoặc xóa thư mục dự án khi chưa sao lưu. Không chia sẻ thư mục database qua Git.

### 9.3. Backend và cấu hình cục bộ

API chạy ở `http://127.0.0.1:8081/api/v1`. Setup chọn JDK, dùng Gradle Wrapper biên dịch tương thích Java 17, tạo JWT secret riêng và mã hóa bằng Windows DPAPI. Start chạy JAR trong `backend/build/libs`. Sau khi sửa Java cần dừng ứng dụng và chạy lại Setup.

Thông thường không cần tạo file cấu hình. Nếu không tự tìm thấy công cụ, chạy `copy .env.example .env` ở thư mục gốc khi chưa có `.env`. Điền đường dẫn thực, không đặt dấu ngoặc kép. Ví dụ:

```dotenv
BLUEMOON_PG_BIN=C:\Program Files\PostgreSQL\19\bin
BLUEMOON_JDK=C:\Program Files\Java\jdk-22
BLUEMOON_STRIPE_CLI=C:\stripe\stripe.exe
BLUEMOON_STRIPE=auto
```

Chỉ điền dòng cần thay đổi. Không đặt mật khẩu hoặc khóa Stripe vào file này. Nếu Setup báo cổng bận, chạy `Stop-BlueMoon.bat -Check` để kiểm tra trước khi dừng. Nếu không khởi động được PostgreSQL, kiểm tra đúng phiên bản và `.bluemoon/data/postgres.log`. Khi tạo mới bị lỗi, xem log trong `.bluemoon/init-*`.

### 9.4. Frontend và kiểm tra trạng thái

Vite dùng `http://127.0.0.1:5181`. Dùng đúng địa chỉ này để khớp CORS và phiên đăng nhập. Lưu file React để Vite tự tải lại. Xem thêm [hướng dẫn frontend](frontend/README.md).

| Lệnh CMD | Chức năng |
| --- | --- |
| `Start-BlueMoon.bat -Check` | Kiểm tra các dịch vụ đang chạy, không mở trình duyệt |
| `Start-BlueMoon.bat -NoBrowser` | Khởi chạy không mở trình duyệt |
| `Stop-BlueMoon.bat -Check` | Hiện các tiến trình dự kiến dừng |
| `Stop-BlueMoon.bat` | Dừng Vite, listener Stripe của dự án, backend và PostgreSQL riêng. Các giao dịch SQL chưa commit sẽ bị hủy |

### 9.5. Stripe webhook local

Stripe là tùy chọn. Khi không có khóa, vẫn đăng nhập, lập hóa đơn, gửi chứng từ và duyệt thanh toán thủ công được.

1. Cài Stripe CLI, dừng dự án rồi chạy `Setup-BlueMoon.bat -Stripe`. Đăng nhập CLI bằng trình duyệt và nhập khóa `sk_test_...` của cùng sandbox khi được hỏi.
2. Khóa được mã hóa theo tài khoản Windows tại `%LOCALAPPDATA%\BlueMoon\stripe-test.dpapi`. Start dùng lại khóa đã lưu trên cùng máy và cùng tài khoản. Đổi khóa bằng `Start-BlueMoon.bat -ResetStripeKey` rồi khởi động lại.
3. Chạy `Start-BlueMoon.bat`. Script lấy webhook secret từ CLI và chuyển sự kiện đến `http://127.0.0.1:8081/api/v1/payments/stripe/webhook`. Giữ cửa sổ listener mở. Dùng `Start-BlueMoon.bat -NoStripe` khi khởi động từ trạng thái tắt hoặc đặt `BLUEMOON_STRIPE=off` để tắt Stripe.
4. Trên máy mới, đăng nhập cư dân A101, mở hóa đơn và chọn Stripe thử nghiệm. Kiểm tra CLI có `checkout.session.completed` trả HTTP 200, lịch sử có `SUCCEEDED` và hóa đơn chuyển sang `PAID` khi trả đủ. Nếu đã thanh toán nhưng giao dịch còn chờ, kiểm tra webhook trước khi thử lại.

## 10. Phân chia công việc cho 6 thành viên

### Nguyên tắc chia

- Chia theo **module dọc (vertical slice)**: mỗi người chịu trách nhiệm
  DB/migration + Backend API + Frontend + test cho module của mình.
- Mỗi người bàn giao code chạy được, không chỉ giao diện hoặc chỉ API.
- Các phần dùng chung (design system, cấu hình dự án, chuẩn API, auth
  contract) được thống nhất trước; không để một người phải làm toàn bộ
  tích hợp.
- Các thành viên review chéo theo cặp.

### 10.1. Bảng phân công

| Thành viên       | Module phụ trách                                       | Backend + DB                                                                                                                                    | Frontend                                                                                                       | Test/bàn giao                                                                  |
| :----------------- | :------------------------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------ |
| **Member 1** | Authentication, RBAC, User Management                    | roles/users, password hashing, JWT access/refresh, register/login/logout/me, permission dependencies, bootstrap ADMIN, quản lý tài khoản    | Login, Resident Register, profile/security, Admin User Management, route guards                                | Test auth, role matrix, locked account, IDOR/unauthorized access                |
| **Member 2** | Building, Apartment, Resident                            | buildings, apartments, residents, apartment_residents; CRUD, liên kết cư dân-căn hộ, lịch sử cư trú                                   | Building list/detail, Apartment CRUD, Resident list/detail, apartment-resident forms, My Apartment             | Test CRUD, duplicate apartment, resident-apartment access                       |
| **Member 3** | Fee, Utility                                             | fee_categories, fee_rates, utility_readings; lịch sử đơn giá, validation chỉ số, tính tiêu thụ                                        | Fee categories/rates, Utility readings, filters/import form nếu nhóm thống nhất                            | Test hiệu lực đơn giá, chỉ số hợp lệ, duplicate readings               |
| **Member 4** | Invoice, Manager & Resident Dashboard                    | invoices, invoice_items; generate/issue/adjust, snapshot giá và khoản phí, chống hóa đơn trùng; dashboard aggregates                   | Invoice list/detail/create/preview, Resident My Invoices/Invoice Details, dashboards                           | Test tính tiền, kỳ hóa đơn, phân quyền xem hóa đơn, dashboard totals |
| **Member 5** | Payment, Stripe Checkout, Payment History, Notifications | payments, Stripe Checkout Session, manual payment proof/approval, webhook verification/idempotency, notifications; cập nhật invoice sau payment | Payment page, Stripe redirect/result, upload proof, Manager approval, Payment History, notification center | Test Stripe webhook, proof required, approval/rejection, giới hạn số tiền còn nợ, ownership |
| **Member 6** | Debt, Reports, Maintenance, Audit                        | debt queries, revenue/collection/debt reports, maintenance_requests, audit_logs; export CSV                                                 | Debt management, Reports charts/tables/export, Maintenance request/admin handling, audit view phù hợp quyền | Test debt calculations, report date filters, maintenance lifecycle, export      |

### 10.2. Cân bằng khối lượng

Member 5 có tích hợp Stripe/webhook phức tạp; Member 6 có nhiều màn hình
báo cáo/nghiệp vụ. Để cân bằng:

- Member 5 chỉ phụ trách payment flow, Stripe, lịch sử thanh toán và
  Notification Center cơ bản; không làm email/SMS.
- Member 6 chỉ làm các báo cáo theo 3 nhóm trong SRS, export CSV.
  Audit log chỉ hiển thị/filter,
  không xây dựng hệ thống phân tích log.
- Member 4 làm dashboard tổng hợp để giảm tải dashboard cho Member 6.
- Member 1 cung cấp auth/permission contract sớm để các thành viên khác
  tích hợp, nhưng không nhận làm hộ phân quyền ở từng module.
- Mỗi người phải viết tests cho module của mình và tham gia ít nhất một
  lượt code review cho thành viên khác.

### 10.3. Phân công review chéo

| Người viết | Người review |
| :------------ | :------------- |
| Member 1      | Member 4       |
| Member 2      | Member 5       |
| Member 3      | Member 6       |
| Member 4      | Member 1       |
| Member 5      | Member 2       |
| Member 6      | Member 3       |

## 11. Kế hoạch phát triển theo giai đoạn

| Giai đoạn          | Công việc                                                               | Kết quả                      |
| :------------------- | :------------------------------------------------------------------------ | :----------------------------- |
| 0\. Khởi tạo       | Repo, Windows BAT / PowerShell, FE/BE skeleton, lint, env example, branch rules     | Tất cả chạy local           |
| 1\. Contract         | Chốt ERD, migration đầu tiên, API naming, response/error format, RBAC | FE/BE thống nhất hợp đồng |
| 2\. Core data        | Auth/RBAC, building/apartment/resident, fee/utility                       | Quản lý dữ liệu nền       |
| 3\. Billing          | Generate invoice, view invoice, debt calculations                         | Có quy trình thu phí        |
| 4\. Payment          | Stripe test Checkout, manual payment proof and Manager approval, webhook, payment history | Thanh toán demo end-to-end |
| 5\. Support & report | Notifications, maintenance, reports, dashboards, exports                  | Hoàn thiện module            |
| 6\. Stabilization    | Integration tests, security checks, bug fixing, seed data, demo script    | Bản demo tích hợp           |

## 12. Quy ước Git và code review

### Branch

```text
main
develop
feature/auth-login
feature/apartment-management
feature/fee-management
feature/invoice-generation
feature/stripe-payment
feature/reports-debt
```

- Không commit trực tiếp lên `main`.
- Mỗi task có branch riêng, tạo Pull Request vào `develop`.
- Ít nhất một thành viên khác review trước khi merge.
- Không merge nếu migration lỗi, test thất bại hoặc lint lỗi.

### Commit convention

```text
feat(auth): add resident registration
feat(invoice): generate monthly invoices
fix(payment): prevent duplicate webhook processing
test(debt): add outstanding balance tests
docs(api): update endpoint documentation
refactor(resident): split resident service
```

### Coding rules

- Backend dùng Spring Boot, tách controller, service, repository và DTO cho request/response.
- Frontend: TypeScript strict; ESLint + Prettier; tránh `any`.
- API: pagination cho danh sách; filter/sort có giới hạn; lỗi trả về
  format thống nhất.
- Database: thay đổi schema qua migration SQL; không sửa schema trực
  tiếp trên DB dùng chung.
- Mỗi PR cần mô tả thay đổi, cách test, ảnh UI nếu có, migration nếu có.

## 13. Definition of Done

Một chức năng chỉ được xem là hoàn thành khi:

- Có migration/schema nếu cần.
- Có Backend endpoint và validation.
- Có kiểm tra quyền ở Backend.
- Có UI loading, empty, success và error states.
- Có test cho luồng chính và ít nhất một trường hợp lỗi.
- Không lộ secret hoặc dữ liệu nhạy cảm.
- API docs được cập nhật.
- Đã review và merge vào `develop`.

## 14. Kiểm thử nghiệm thu tối thiểu

1. Admin tạo Manager; Manager không thể tự nâng role.
2. Resident đăng ký bằng invitation hợp lệ; không thể đăng ký
   ADMIN/MANAGER.
3. Resident A không xem được hóa đơn/căn hộ của Resident B.
4. Manager tạo căn hộ, cư dân, loại phí và nhập chỉ số điện/nước.
5. Manager tạo một hóa đơn cho mỗi căn hộ/hộ gia đình trong kỳ; không
   tạo trùng hóa đơn cho cùng căn hộ/kỳ.
6. Hóa đơn lưu snapshot đơn giá/diễn giải; thay đổi đơn giá sau này
   không làm thay đổi hóa đơn cũ.
7. Resident thanh toán bằng Stripe sandbox; webhook hợp lệ cập nhật
   payment/invoice đúng một lần.
8. Resident gửi thanh toán thủ công không thể tạo yêu cầu nếu không đính
   kèm bằng chứng; payment chỉ làm giảm số dư sau khi Manager duyệt.
9. Refresh success page hoặc gửi webhook lặp không làm tăng số tiền đã
   thanh toán; khoản thanh toán mới không vượt quá số dư còn lại.
10. Giao dịch thất bại/hủy hoặc thanh toán thủ công bị từ chối không
    được tính là đã thanh toán.
11. Debt report khớp với hóa đơn trừ các khoản thanh toán thành công/đã
    xác nhận.
12. Manager xem được báo cáo theo khoảng thời gian và xuất file.
13. Resident gửi yêu cầu sửa chữa; Manager cập nhật trạng thái; Resident
    xem được tiến độ.

## 15. Tài liệu tham khảo kỹ thuật

- [Spring Boot](https://spring.io/projects/spring-boot)
- [React](https://react.dev/)
- [Vite](https://vite.dev/)
- [Spring Data JPA](https://spring.io/projects/spring-data-jpa)
- [Gradle](https://gradle.org/)
- [PostgreSQL](https://www.postgresql.org/docs/)
- [Stripe Checkout](https://docs.stripe.com/checkout/quickstart)
- [Stripe Checkout fulfillment and
  webhooks](https://docs.stripe.com/checkout/fulfillment)
- [Stripe global availability](https://stripe.com/global)
- [Stripe pricing](https://stripe.com/pricing)

---

## 16. Các quyết định đã chốt

1. Resident tự đăng ký bằng invitation code. Manager được xóa tài khoản
   Resident và các tài khoản khác trong phạm vi được phân quyền.
2. Mỗi căn hộ (hộ gia đình) có một hóa đơn cho mỗi kỳ.
3. Một hóa đơn có thể được thanh toán nhiều lần; số tiền mỗi lần tối đa
   bằng số dư còn lại.
4. Đơn vị tiền tệ là VND.
5. Hỗ trợ thanh toán thủ công nếu Resident đính kèm bằng chứng; khoản
   thanh toán chỉ làm giảm số dư sau khi Manager duyệt. Stripe Checkout
   cũng được hỗ trợ.
6. MVP chỉ xuất báo cáo CSV.

**Ưu tiên MVP:** Auth/RBAC → quản lý căn hộ/cư dân → phí/chỉ số →
tạo/xem hóa đơn → thanh toán Stripe test → công nợ/báo cáo. Notification
và Maintenance có thể triển khai song song sau khi các luồng cốt lõi ổn
định.

---

## 17. Quy tắc định dạng Request và Response

### Request

- Request body dùng JSON với các cặp key-value đơn giản. Sử dụng đúng tên
  trường được định nghĩa cho từng endpoint; không bọc các trường trong
  object `data` bổ sung.
- Endpoint cần xác thực yêu cầu header
  `Authorization: Bearer <accessToken>`. Backend xác thực JWT, đồng thời
  kiểm tra role và phạm vi tài nguyên được phép truy cập.

```json
{
  "email": "resident@example.com",
  "password": "example-password"
}
```

### Response

- Mọi API response đều dùng chung cấu trúc ở cấp cao nhất:

```json
{
  "code": 200,
  "data": {}
}
```

- `code` là số và phải trùng với HTTP status code.
- Khi thành công, `data` chứa dữ liệu response cần thiết. Khi có lỗi,
  `data` chứa thông báo lỗi và thông tin chi tiết liên quan. HTTP status
  và `code` phải thống nhất trong cả response thành công lẫn response lỗi.

---

## 18. Hợp đồng Request và Response của API

Phần này mô tả hợp đồng API Spring Boot dành cho frontend. Các đường dẫn
dưới đây được tính tương đối từ `/api/v1`. Trường trong request JSON là
các cặp key-value đơn giản, không bọc thêm object. UUID trong path/query
được gửi dưới dạng chuỗi; ngày theo ISO-8601 (`YYYY-MM-DD`), thời điểm
theo ISO-8601 date-time và số tiền là số thập phân theo VND. Trừ khi có
ghi chú **Public**, hãy gửi header `Authorization: Bearer <accessToken>`.
Backend kiểm tra role và phạm vi tài nguyên của người dùng đã đăng nhập.

Response thành công có dạng `{"code": <HTTP status>, "data": <value>}`.
Lỗi dùng cùng envelope; `data` chứa `message`, có thể có `details`,
`path` và `timestamp`. Dữ liệu phân trang trong `data` gồm các trường
`items`, `page`, `size`, `totalElements` và `totalPages`.
Truyền bộ lọc và thông tin phân trang qua query parameter của GET; không
gửi request body cho GET. Trừ khi ghi chú khác, request thay đổi dữ liệu
nhận JSON theo DTO đã nêu và trả DTO response tương ứng bên trong `data`.

### Xác thực và tài khoản

| Phương thức và đường dẫn | Request | Dữ liệu response | Quyền truy cập |
| --- | --- | --- | --- |
| `POST /auth/register` | `AuthRequests.RegisterResident`: `email`, `password`, `invitationCode`, `fullName`, `phone` | `AuthResponses.CurrentUser` (201) | Công khai; chỉ đăng ký Resident |
| `POST /auth/login` | `AuthRequests.Login`: `email`, `password` | `AuthResponses.Token` | Công khai |
| `POST /auth/refresh` | `AuthRequests.RefreshToken`: `refreshToken` | `AuthResponses.Token` | Công khai |
| `POST /auth/logout` | `AuthRequests.Logout`: `refreshToken` | `OperationResponse` | Công khai; thu hồi refresh token đã gửi |
| `GET /auth/me` | — | `AuthResponses.CurrentUser` | Đã đăng nhập |
| `POST /auth/change-password` | `AuthRequests.ChangePassword`: `currentPassword`, `newPassword` | `OperationResponse` | Đã đăng nhập |
| `POST /admin/users` | `UserRequests.Create`: `email`, `password`, `fullName`, `phone`, `role` | `UserResponse` (201) | ADMIN |
| `GET /admin/users` | Query: `role`, `status`, `page`, `size` (mặc định page 0, size 20) | `PageResponse<UserResponse>` | ADMIN |
| `GET /admin/users/{id}` | — | `UserResponse` | ADMIN |
| `PUT /admin/users/{id}` | `UserRequests.Update`: `fullName`, `phone`, `avatarUrl` | `UserResponse` | ADMIN |
| `PATCH /admin/users/{id}/status` | `UserRequests.UpdateStatus`: `status` | `UserResponse` | ADMIN |
| `DELETE /admin/users/{id}` | — | `OperationResponse` | ADMIN |
| `DELETE /users/{id}` | — | `OperationResponse` | MANAGER; chỉ tài khoản trong phạm vi quản lý |

Ví dụ chi tiết (các endpoint khác trong bảng dùng các trường của DTO ghi
ở cột Request và Response data; GET không có request body, bộ lọc nằm ở
query string):

#### `POST /auth/register`

Trường request: `email`, `password`, `invitationCode`, `fullName`, `phone`.
Trường response: `id`, `email`, `fullName`, `role`, `status`, `emailVerifiedAt`.

Request:

```json
{
  "email": "resident@example.com",
  "password": "example-password",
  "invitationCode": "INV-EXAMPLE-2026",
  "fullName": "Nguyen Van An",
  "phone": "+84901234567"
}
```

Response (HTTP 201):

```json
{
  "code": 201,
  "data": {
    "id": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
    "email": "resident@example.com",
    "fullName": "Nguyen Van An",
    "role": "RESIDENT",
    "status": "ACTIVE",
    "emailVerifiedAt": null
  }
}
```

#### `POST /auth/login` and `POST /auth/refresh`

`/auth/login` request fields: `email`, `password`. `/auth/refresh` request
field: `refreshToken`. Both return fields `tokenType`, `accessToken`,
`refreshToken`, `expiresInSeconds`.

```json
{
  "email": "resident@example.com",
  "password": "example-password"
}
```

```json
{
  "refreshToken": "<refresh-token>"
}
```

Response (HTTP 200):

```json
{
  "code": 200,
  "data": {
    "tokenType": "Bearer",
    "accessToken": "<access-token>",
    "refreshToken": "<refresh-token>",
    "expiresInSeconds": 900
  }
}
```

#### `POST /auth/logout` and `POST /auth/change-password`

Request fields respectively: `refreshToken`; `currentPassword`,
`newPassword`. Both return `successful`, `message`.

```json
{
  "refreshToken": "<refresh-token>"
}
```

```json
{
  "currentPassword": "old-password",
  "newPassword": "new-password"
}
```

Response (HTTP 200):

```json
{
  "code": 200,
  "data": {
    "successful": true,
    "message": "Operation completed"
  }
}
```

#### `GET /auth/me`

Request: no body; send the bearer token. Response uses the same current-user
fields as `/auth/register`.

```json
{
  "code": 200,
  "data": {
    "id": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
    "email": "resident@example.com",
    "fullName": "Nguyen Van An",
    "role": "RESIDENT",
    "status": "ACTIVE",
    "emailVerifiedAt": null
  }
}
```

#### `POST /admin/users`, `PUT /admin/users/{id}`, and `PATCH /admin/users/{id}/status`

Create fields: `email`, `password`, `fullName`, `phone`, `role`. Update
fields: `fullName`, `phone`, `avatarUrl`. Status update field: `status`.
All return a `UserResponse` with `id`, `role`, `email`, `fullName`,
`phone`, `avatarUrl`, `status`, `emailVerifiedAt`, `lastLoginAt`,
`createdAt`, and `updatedAt`.

```json
{
  "email": "manager@example.com",
  "password": "example-password",
  "fullName": "Tran Thi Binh",
  "phone": "+84901234567",
  "role": "MANAGER"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "da29a980-bbaf-4f5e-9541-cc94127e45a8",
    "role": "MANAGER",
    "email": "manager@example.com",
    "fullName": "Tran Thi Binh",
    "phone": "+84901234567",
    "avatarUrl": null,
    "status": "ACTIVE",
    "emailVerifiedAt": null,
    "lastLoginAt": null,
    "createdAt": "2026-12-17T10:30:00+07:00",
    "updatedAt": "2026-12-17T10:30:00+07:00"
  }
}
```

#### `POST /residents`, `PUT /residents/me`, and `PUT /residents/{id}`

Request fields: `userId`, `fullName`, `phone`, `email`, `identityNumber`,
`dateOfBirth`, `emergencyContactName`, `emergencyContactPhone`.
`userId` is omitted for self-service profile updates. Response data is a
`ResidentResponses.Resident` object.

```json
{
  "userId": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
  "fullName": "Nguyen Van An",
  "phone": "+84901234567",
  "email": "resident@example.com",
  "identityNumber": "012345678901",
  "dateOfBirth": "1990-04-15",
  "emergencyContactName": "Nguyen Thi Hoa",
  "emergencyContactPhone": "+84907654321"
}
```

```json
{
  "code": 200,
  "data": {
    "id": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
    "userId": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
    "fullName": "Nguyen Van An",
    "phone": "+84901234567",
    "email": "resident@example.com",
    "identityNumber": "012345678901",
    "dateOfBirth": "1990-04-15",
    "emergencyContactName": "Nguyen Thi Hoa",
    "emergencyContactPhone": "+84907654321",
    "apartments": []
  }
}
```

### Lời mời, tòa nhà, căn hộ và cư dân

| Phương thức và đường dẫn | Request | Dữ liệu response | Quyền truy cập |
| --- | --- | --- | --- |
| `POST /invitations` | `InvitationRequests.Create`: `apartmentId`, `relationship`, `primary`, `expiresAt` | `InvitationCodeResponse` (201) | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /buildings` | `BuildingRequests.Upsert`: `name`, `address`, `description`, `managerId` | `BuildingResponse` (201) | ADMIN, MANAGER |
| `GET /buildings` | Query: `name`, `managerId`, `page`, `size` | `PageResponse<BuildingResponse>` | ADMIN, MANAGER |
| `GET /buildings/{id}` | — | `BuildingResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `PUT /buildings/{id}` | `BuildingRequests.Upsert`: `name`, `address`, `description`, `managerId` | `BuildingResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `DELETE /buildings/{id}` | — | `OperationResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /apartments` | `ApartmentRequests.Upsert`: `buildingId`, `apartmentNumber`, `floorNumber`, `areaSqm`, `status`, `description` | `ApartmentResponse` (201) | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /apartments` | Query: `buildingId`, `status`, `page`, `size` | `PageResponse<ApartmentResponse>` | ADMIN, MANAGER; dữ liệu Resident giới hạn theo phạm vi |
| `GET /apartments/{id}` | — | `ApartmentResponse` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `PUT /apartments/{id}` | `ApartmentRequests.Upsert`: `buildingId`, `apartmentNumber`, `floorNumber`, `areaSqm`, `status`, `description` | `ApartmentResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `DELETE /apartments/{id}` | — | `OperationResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /residents` | `ResidentRequests.Upsert`: `userId`, `fullName`, `phone`, `email`, `identityNumber`, `dateOfBirth`, các trường liên hệ khẩn cấp | `ResidentResponses.Resident` (201) | ADMIN, MANAGER |
| `GET /residents` | Query: `apartmentId`, `buildingId`, `name`, `page`, `size` | `PageResponse<ResidentResponses.Resident>` | ADMIN, MANAGER |
| `GET /residents/me` | — | `ResidentResponses.Resident` | RESIDENT |
| `PUT /residents/me` | `ResidentRequests.Upsert`: `fullName` và các trường hồ sơ/liên hệ không bắt buộc | `ResidentResponses.Resident` | RESIDENT |
| `GET /residents/{id}` | — | `ResidentResponses.Resident` | ADMIN, MANAGER trong phạm vi; Resident chỉ xem hồ sơ của mình |
| `PUT /residents/{id}` | `ResidentRequests.Upsert`: `userId`, `fullName`, `phone`, `email`, `identityNumber`, `dateOfBirth`, các trường liên hệ khẩn cấp | `ResidentResponses.Resident` | ADMIN, MANAGER trong phạm vi; Resident chỉ sửa hồ sơ của mình |
| `DELETE /residents/{id}` | — | `OperationResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /residents/{id}/apartments` | `ResidentRequests.LinkToApartment`: `apartmentId`, `relationship`, `primary`, `startDate` | `ResidentResponses.ApartmentResidency` (201) | ADMIN, MANAGER |
| `PATCH /apartment-residencies/{linkId}/end` | `ResidentRequests.EndResidency`: `endDate` | `ResidentResponses.ApartmentResidency` | ADMIN, MANAGER |

#### `POST /invitations`

Trường request: `apartmentId`, `relationship`, `primary`, `expiresAt`.
Response fields: `id`, `code`, `apartmentId`, `relationship`, `primary`, `expiresAt`.

Request:

```json
{
  "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
  "relationship": "OWNER",
  "primary": true,
  "expiresAt": "2026-12-31T23:59:59+07:00"
}
```

Response:

```json
{
  "code": 201,
  "data": {
    "id": "9d11f3ed-cfd0-4200-b756-486fb2f037fd",
    "code": "INV-EXAMPLE-2026",
    "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
    "relationship": "OWNER",
    "primary": true,
    "expiresAt": "2026-12-31T23:59:59+07:00"
  }
}
```

#### `POST /buildings` and `PUT /buildings/{id}`

Request fields: `name`, `address`, `description`, `managerId`. Response
fields: `id`, `name`, `address`, `description`, `managerId`, `managerName`,
`createdAt`, `updatedAt`.

```json
{
  "name": "Blue Moon Tower",
  "address": "1 Example Street, Ho Chi Minh City",
  "description": "Residential building",
  "managerId": "da29a980-bbaf-4f5e-9541-cc94127e45a8"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "8a93fe1c-9f57-48c5-a7f7-9e116cf14492",
    "name": "Blue Moon Tower",
    "address": "1 Example Street, Ho Chi Minh City",
    "description": "Residential building",
    "managerId": "da29a980-bbaf-4f5e-9541-cc94127e45a8",
    "managerName": "Tran Thi Binh",
    "createdAt": "2026-12-17T10:30:00+07:00",
    "updatedAt": "2026-12-17T10:30:00+07:00"
  }
}
```

#### `POST /apartments` and `PUT /apartments/{id}`

Request fields: `buildingId`, `apartmentNumber`, `floorNumber`, `areaSqm`,
`status`, `description`. Response fields: `id`, `buildingId`,
`buildingName`, `apartmentNumber`, `floorNumber`, `areaSqm`, `status`,
`description`, `createdAt`, `updatedAt`.

```json
{
  "buildingId": "8a93fe1c-9f57-48c5-a7f7-9e116cf14492",
  "apartmentNumber": "A-1201",
  "floorNumber": 12,
  "areaSqm": 75.5,
  "status": "OCCUPIED",
  "description": "Two-bedroom apartment"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
    "buildingId": "8a93fe1c-9f57-48c5-a7f7-9e116cf14492",
    "buildingName": "Blue Moon Tower",
    "apartmentNumber": "A-1201",
    "floorNumber": 12,
    "areaSqm": 75.5,
    "status": "OCCUPIED",
    "description": "Two-bedroom apartment",
    "createdAt": "2026-12-17T10:30:00+07:00",
    "updatedAt": "2026-12-17T10:30:00+07:00"
  }
}
```

### Khoản phí và chỉ số tiện ích

| Phương thức và đường dẫn | Request | Dữ liệu response | Quyền truy cập |
| --- | --- | --- | --- |
| `POST /fee-categories` | `FeeRequests.CreateCategory`: `name`, `calculationMethod`, `description` không bắt buộc | `FeeResponses.Category` (201) | ADMIN, MANAGER |
| `GET /fee-categories` | Query: `search`, `active` | Danh sách `FeeResponses.Category` | ADMIN, MANAGER |
| `GET /fee-categories/{id}` | — | `FeeResponses.Category` | ADMIN, MANAGER |
| `PUT /fee-categories/{id}` | `FeeRequests.UpdateCategory` | `FeeResponses.Category` | ADMIN, MANAGER |
| `DELETE /fee-categories/{id}` | — | `OperationResponse` | ADMIN, MANAGER |
| `POST /fee-categories/{id}/rates` | `FeeRequests.CreateRate`: `amount`, `effectiveFrom`, `effectiveTo` không bắt buộc | `FeeResponses.Rate` (201) | ADMIN, MANAGER |
| `GET /fee-rates` | Query: `feeCategoryId`, `effectiveOn`, `currentOnly` | Danh sách `FeeResponses.Rate` | ADMIN, MANAGER |
| `POST /utility-readings` | `UtilityReadingRequests.Create`: `apartmentId`, `feeCategoryId`, `billingPeriod`, `previousReading`, `currentReading`, `readingDate` | `UtilityReadingResponse` (201) | ADMIN, MANAGER scoped |
| `GET /utility-readings` | Query: required `apartmentId`, `billingPeriod` | List of `UtilityReadingResponse` | ADMIN, MANAGER scoped |
| `GET /utility-readings/{id}` | — | `UtilityReadingResponse` | ADMIN, MANAGER scoped |
| `PUT /utility-readings/{id}` | `UtilityReadingRequests.Update` | `UtilityReadingResponse` | ADMIN, MANAGER scoped |

#### `POST /fee-categories` and `PUT /fee-categories/{id}`

Request fields: `name`, `description`, `calculationMethod`, `unit`,
`active`. Response fields: `id`, `name`, `description`,
`calculationMethod`, `unit`, `active`, `createdAt`, `updatedAt`.

```json
{
  "name": "Electricity",
  "description": "Monthly electricity consumption",
  "calculationMethod": "METERED",
  "unit": "kWh",
  "active": true
}
```

```json
{
  "code": 201,
  "data": {
    "id": "c11348f8-e32f-4c42-93eb-74f3cb45f902",
    "name": "Electricity",
    "description": "Monthly electricity consumption",
    "calculationMethod": "METERED",
    "unit": "kWh",
    "active": true,
    "createdAt": "2026-12-17T10:30:00+07:00",
    "updatedAt": "2026-12-17T10:30:00+07:00"
  }
}
```

#### `POST /fee-categories/{id}/rates`

Request fields: `unitPrice`, `effectiveFrom`, optional `effectiveTo`.
Response is a rate object with `id`, `feeCategoryId`, `unitPrice`,
`effectiveFrom`, and `effectiveTo`.

```json
{
  "unitPrice": 3500.00,
  "effectiveFrom": "2026-01-01",
  "effectiveTo": null
}
```

```json
{
  "code": 201,
  "data": {
    "id": "8c4ab0b8-4cdf-4d94-935e-e93f80e13331",
    "feeCategoryId": "c11348f8-e32f-4c42-93eb-74f3cb45f902",
    "unitPrice": 3500.00,
    "effectiveFrom": "2026-01-01",
    "effectiveTo": null
  }
}
```

#### `POST /utility-readings` and `PUT /utility-readings/{id}`

Request fields: `apartmentId`, `feeCategoryId`, `billingPeriod`,
`previousReading`, `currentReading`, `notes`. Response adds `id`,
`consumption`, `recordedBy`, and `recordedAt`.

```json
{
  "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
  "feeCategoryId": "c11348f8-e32f-4c42-93eb-74f3cb45f902",
  "billingPeriod": "2026-12-01",
  "previousReading": 1200.0,
  "currentReading": 1342.5,
  "notes": "December meter reading"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "d3d4a738-9cd4-49ed-a914-6a2b291e1402",
    "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
    "feeCategoryId": "c11348f8-e32f-4c42-93eb-74f3cb45f902",
    "billingPeriod": "2026-12-01",
    "previousReading": 1200.0,
    "currentReading": 1342.5,
    "consumption": 142.5,
    "recordedBy": "da29a980-bbaf-4f5e-9541-cc94127e45a8",
    "recordedAt": "2026-12-17T10:30:00+07:00",
    "notes": "December meter reading"
  }
}
```

### Hóa đơn và thanh toán

Hóa đơn được lập cho căn hộ/hộ gia đình, không phải cho từng cư dân.
Cư dân có thể thanh toán nhiều lần; số tiền mỗi lần không vượt quá số dư
còn lại. Yêu cầu thanh toán thủ công phải đính kèm bằng chứng và chỉ
Manager duyệt mới làm giảm số dư hóa đơn.

| Phương thức và đường dẫn | Request | Dữ liệu response | Quyền truy cập |
| --- | --- | --- | --- |
| `POST /invoices` | `InvoiceRequests.Generate`: `apartmentId`, `billingPeriod` | `InvoiceResponses.Invoice` (201) | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /invoices/generate` | `InvoiceRequests.Generate`: `apartmentId` hoặc `buildingId`, và `billingPeriod` | Một hóa đơn hoặc `InvoiceResponses.GenerationResult` (201) | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /invoices` | Bộ lọc query: `buildingId`, `apartmentId`, `billingPeriod`, `status`, bắt buộc `page`, `size` | `PageResponse<InvoiceResponses.Invoice>` | ADMIN, MANAGER trong phạm vi; Resident chỉ xem dữ liệu của mình |
| `GET /invoices/{id}` | — | `InvoiceResponses.Invoice` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `POST /invoices/{id}/issue` | — | `InvoiceResponses.Invoice` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `PATCH /invoices/{id}/adjust` | `InvoiceRequests.Adjustment`: thông tin/lý do điều chỉnh | `InvoiceResponses.Invoice` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /payments` | Bộ lọc query: `invoiceId`, `status`, bắt buộc `page`, `size` | `PageResponse<PaymentResponses.Payment>` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /payments/my-history` | Query: `page`, `size` (mặc định 0, 20) | `PageResponse<PaymentResponses.Payment>` | RESIDENT |
| `GET /payments/{id}` | — | `PaymentResponses.Payment` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `POST /payments/checkout-session` | `PaymentRequests.CreateCheckoutSession`: `invoiceId`, `amount` | `PaymentResponses.CheckoutSession` (201) | RESIDENT, hóa đơn của mình |
| `POST /payments/manual` | `PaymentRequests.SubmitManualPayment`: `invoiceId`, `amount`, `proofAttachmentId`, `notes` không bắt buộc | `PaymentResponses.Payment` (201) | RESIDENT; cần tải bằng chứng lên trước |
| `POST /payments/{id}/approve` | — | `PaymentResponses.Payment` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /payments/{id}/reject` | `PaymentRequests.RejectManualPayment`: `reason` | `PaymentResponses.Payment` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /payments/proof` | Multipart form: trường tệp `file` | `PaymentResponses.Attachment` (201) | RESIDENT |
| `GET /payments/proof/{id}` | — | `PaymentResponses.Attachment` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `GET /payments/proof/{id}/content` | — | Metadata tệp và nội dung tệp Base64 trong JSON `data` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `DELETE /payments/proof/{id}` | — | `OperationResponse` | RESIDENT, bằng chứng của mình chưa được gắn vào thanh toán |
| `POST /payments/stripe/webhook` | Raw body sự kiện Stripe và header `Stripe-Signature` (không dùng request DTO/envelope JSON thông thường) | `StripeWebhookResponse` | Xác thực chữ ký Stripe |

#### `POST /invoices` and `POST /invoices/generate`

Request fields: exactly one of `apartmentId` or `buildingId`, and
`billingPeriod` (first day of the month). Both return an invoice or a
generation result inside the common envelope.

```json
{
  "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
  "buildingId": null,
  "billingPeriod": "2026-12-01"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "874fdd62-16dc-41ed-87d2-32c30fe3dbaa",
    "apartmentId": "7ddf17ad-9a57-4e1a-8861-3bcbe781a222",
    "billingPeriod": "2026-12-01",
    "status": "DRAFT",
    "totalAmount": 498750.00,
    "paidAmount": 0.00,
    "remainingAmount": 498750.00,
    "items": []
  }
}
```

#### `POST /payments/checkout-session`

Request fields: `invoiceId`, `amount`. Response contains payment and
provider checkout session details, including its redirect URL.

```json
{
  "invoiceId": "874fdd62-16dc-41ed-87d2-32c30fe3dbaa",
  "amount": 200000.00
}
```

```json
{
  "code": 201,
  "data": {
    "paymentId": "35c10d4d-3879-41fc-93a4-18562209cf49",
    "checkoutUrl": "https://checkout.stripe.com/example",
    "expiresAt": "2026-12-17T11:30:00+07:00"
  }
}
```

#### `POST /payments/manual`

Request fields: `invoiceId`, `amount`, `proofAttachmentId`, optional
`notes`. Upload proof using `POST /payments/proof` first. Response is a
pending payment; the invoice balance changes only after Manager approval.

```json
{
  "invoiceId": "874fdd62-16dc-41ed-87d2-32c30fe3dbaa",
  "amount": 100000.00,
  "proofAttachmentId": "923ef493-a81a-4168-bb2b-23d878fe7555",
  "notes": "Bank transfer"
}
```

```json
{
  "code": 201,
  "data": {
    "id": "4a22e870-cfb0-42ea-9c29-af979134b75c",
    "invoiceId": "874fdd62-16dc-41ed-87d2-32c30fe3dbaa",
    "amount": 100000.00,
    "currency": "VND",
    "status": "PENDING",
    "method": "MANUAL",
    "proof": {
      "id": "923ef493-a81a-4168-bb2b-23d878fe7555",
      "fileName": "transfer-receipt.jpg",
      "mimeType": "image/jpeg",
      "sizeBytes": 183244,
      "uploadedBy": "a8b735a5-f121-4db5-90be-11a8a6f2094e",
      "uploadedAt": "2026-12-17T10:28:00+07:00"
    },
    "providerTransactionId": null,
    "paidAt": null,
    "confirmedBy": null,
    "createdAt": "2026-12-17T10:30:00+07:00"
  }
}
```

### Công nợ, thông báo, bảo trì, báo cáo, dashboard và nhật ký kiểm toán

| Phương thức và đường dẫn | Request | Dữ liệu response | Quyền truy cập |
| --- | --- | --- | --- |
| `GET /debts` | Bộ lọc query: `buildingId`, `apartmentId`, `status`, bắt buộc `page`, `size` | `PageResponse<DebtResponses.Debt>` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /debts/summary` | Query: `buildingId`, `apartmentId` không bắt buộc | `DebtResponses.Summary` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `POST /notifications` | `NotificationRequests.Create`: `recipientUserIds`, `title`, `message`, `type` | `NotificationResponse` (201) | ADMIN, MANAGER |
| `GET /notifications` | Query: `page`, `size` (mặc định 0, 20) | `PageResponse<NotificationResponse>` | Đã đăng nhập, chỉ xem thông báo của mình |
| `POST /notifications/{id}/read` | — | `NotificationResponse` | Đã đăng nhập, thông báo của mình |
| `POST /maintenance-requests` | `MaintenanceRequests.Create`: `apartmentId`, `title`, `description`, `priority` | `MaintenanceResponse` (201) | RESIDENT, own apartment |
| `GET /maintenance-requests` | Bộ lọc query: `status`, `priority`, `buildingId`, `apartmentId`, bắt buộc `page`, `size` | `PageResponse<MaintenanceResponse>` | ADMIN, MANAGER trong phạm vi; Resident chỉ xem yêu cầu của mình |
| `GET /maintenance-requests/{id}` | — | `MaintenanceResponse` | Đã đăng nhập, trong phạm vi được cấp quyền |
| `PATCH /maintenance-requests/{id}` | `MaintenanceRequests.Update`: các trường cần cập nhật như `status`, `priority`, `managerNote` | `MaintenanceResponse` | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /reports/revenue` | Query: `from`, `to`; Manager cần gửi thêm `buildingId` | `ReportResponses.CsvExport` bên trong API envelope | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /reports/collection` | Query: `from`, `to`; Manager cần gửi thêm `buildingId` | `ReportResponses.CsvExport` bên trong API envelope | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /reports/debts` | Query: `asOfDate`; Manager cần gửi thêm `buildingId` | `ReportResponses.CsvExport` bên trong API envelope | ADMIN, MANAGER trong phạm vi được cấp quyền |
| `GET /dashboard/manager` | — | `DashboardResponses.Manager` | ADMIN, MANAGER scoped |
| `GET /dashboard/resident` | — | `DashboardResponses.Resident` | RESIDENT |
| `GET /audit-logs` | Bộ lọc query: `entityType`, `entityId`, `userId`, `page`, `size` | `PageResponse<AuditLogResponse>` | ADMIN; MANAGER trong phạm vi được cấp quyền |

Nội dung báo cáo CSV được trả trong dữ liệu `CsvExport`, nằm bên trong
API envelope chuẩn. Tải bằng chứng lên bằng `multipart/form-data`; các
request body còn lại dùng `application/json`. Quy tắc bắt buộc, độ dài,
phạm vi và định dạng của từng trường được khai báo bằng validation
annotation trong request DTO; lỗi được trả qua error envelope chung.
