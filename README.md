# 🌙 Blue Moon Apartment Management System

<div align="center">

**Apartment management · Billing · Resident services**

*Tài liệu hướng dẫn phát triển Frontend, Backend, Database và phân chia công việc cho nhóm 6 thành viên.*

</div>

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
  - [8. Cấu trúc thư mục đề xuất](#8-cấu-trúc-thư-mục-đề-xuất)
  - [9. Chạy dự án local](#9-chạy-dự-án-local)
    - [9.1. Clone và cấu hình](#91-clone-và-cấu-hình)
    - [9.2. Khởi động Database](#92-khởi-động-database)
    - [9.3. Backend](#93-backend)
    - [9.4. Frontend](#94-frontend)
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
  - [17. Request and Response Formatting Rules](#17-request-and-response-formatting-rules)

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
| ORM               | SQLAlchemy 2.x                                                               |
| Migration         | Alembic                                                                      |
| Database          | PostgreSQL                                                                   |
| Authentication    | JWT access token + refresh token, password hashing bằng Argon2 hoặc bcrypt |
| Payment           | Stripe Checkout (sandbox/test mode trong giai đoạn phát triển)           |
| API documentation | FastAPI OpenAPI/Swagger                                                      |
| Testing           | Pytest; Vitest + React Testing Library                                       |
| Local environment | Docker Compose                                                               |
| Code quality      | Ruff, Black, Mypy; ESLint, Prettier                                          |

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
các bảng kỹ thuật như `refresh_tokens`, `stripe_webhook_events` để hỗ
trợ bảo mật và xử lý webhook.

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
STRIPE_PUBLISHABLE_KEY=pk_test_replace_me
STRIPE_WEBHOOK_SECRET=whsec_replace_me
STRIPE_CURRENCY=vnd
FRONTEND_URL=http://localhost:5173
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
| Users           | `/admin/users`, `/admin/users/{id}`                                                         | ADMIN                               |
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

## 8. Cấu trúc thư mục đề xuất

```text
blue-moon/
├── frontend/
│   ├── src/
│   │   ├── app/
│   │   ├── components/
│   │   ├── layouts/
│   │   ├── pages/
│   │   │   ├── auth/
│   │   │   ├── admin/
│   │   │   ├── manager/
│   │   │   └── resident/
│   │   ├── features/
│   │   ├── hooks/
│   │   ├── lib/
│   │   ├── services/
│   │   ├── types/
│   │   └── main.tsx
│   ├── package.json
│   └── .env.example
├── backend/
│   ├── app/
│   │   ├── api/v1/endpoints/
│   │   ├── core/
│   │   ├── models/
│   │   ├── schemas/
│   │   ├── repositories/
│   │   ├── services/
│   │   ├── permissions/
│   │   ├── integrations/stripe/
│   │   ├── db/
│   │   └── main.py
│   ├── alembic/
│   ├── tests/
│   ├── pyproject.toml
│   └── .env.example
├── docs/
│   ├── SRS/
│   ├── API.md
│   ├── DATABASE.md
│   └── TEAM_TASKS.md
├── docker-compose.yml
├── .gitignore
└── README.md
```

**Quy tắc tổ chức Backend:** Router chỉ nhận request/response và gọi
service; business logic đặt trong service; truy vấn DB đặt trong
repository hoặc lớp truy cập dữ liệu thống nhất; schema Pydantic dùng để
validate/serialize; model SQLAlchemy mô tả bảng.

## 9. Chạy dự án local

Các lệnh dưới đây là quy ước mục tiêu; nhóm tạo file tương ứng trong quá
trình khởi tạo repository.

### 9.1. Clone và cấu hình

```bash
git clone <repository-url>
cd blue-moon
cp backend/.env.example backend/.env
cp frontend/.env.example frontend/.env
```

Không commit `.env`.

### 9.2. Khởi động Database

```bash
docker compose up -d db
```

### 9.3. Backend

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
alembic upgrade head
uvicorn app.main:app --reload
```

Swagger: `http://localhost:8000/docs`

### 9.4. Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:5173`

### 9.5. Stripe webhook local

Cài Stripe CLI theo tài liệu chính thức, đăng nhập sandbox và forward
webhook tới backend local. Ghi secret được CLI cấp vào
`STRIPE_WEBHOOK_SECRET`. Không dùng webhook secret của môi trường khác.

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
| 0\. Khởi tạo       | Repo, Docker Compose, FE/BE skeleton, lint, env example, branch rules     | Tất cả chạy local           |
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

- Backend: Ruff + Black + Mypy; type hints cho service/repository;
  Pydantic schemas riêng cho request/response.
- Frontend: TypeScript strict; ESLint + Prettier; tránh `any`.
- API: pagination cho danh sách; filter/sort có giới hạn; lỗi trả về
  format thống nhất.
- Database: thay đổi schema qua Alembic migration; không sửa schema trực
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

- [FastAPI](https://fastapi.tiangolo.com/)
- [React](https://react.dev/)
- [Vite](https://vite.dev/)
- [SQLAlchemy](https://docs.sqlalchemy.org/)
- [Alembic](https://alembic.sqlalchemy.org/)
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

## 17. Request and Response Formatting Rules

### Requests

- Request bodies use JSON with simple key-value pairs. Use field names
  defined by the endpoint; do not wrap fields in an extra `data` object.

```json
{
  "email": "resident@example.com",
  "password": "example-password"
}
```

### Responses

- Every API response uses the same top-level structure:

```json
{
  "code": 200,
  "data": {}
}
```

- `code` is a number and must match the HTTP status code.
- `data` contains the necessary response data on success, or the error
  message/details on failure. Keep the HTTP status and `code` consistent
  for both success and error responses.
