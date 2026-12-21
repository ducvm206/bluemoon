# Blue Moon · Frontend

Frontend Blue Moon dùng React, TypeScript và Vite. Sau đăng nhập, Admin và Manager vào /manage/dashboard, Resident vào /me/dashboard. Xem [kế hoạch](../docs/FRONTEND_PLAN.md) và [bảng API Spring Boot](../docs/FRONTEND_API.md).

## Chạy thử tại máy

Mở terminal trong `bluemoon/frontend`. Bản này đã chạy với Node.js 24 và npm 11 trên Windows.

```powershell
npm.cmd ci
npm.cmd run demo
```

Mở [bản xem thử](http://localhost:5174) rồi chọn Quản trị viên, Ban quản lý hoặc Cư dân. Chế độ này sử dụng dữ liệu mẫu chỉ đọc trong trình duyệt. Đăng xuất để đổi vai trò. Không nhập thông tin thật ở chế độ xem thử.

## Chạy cả dự án trên Windows

Từ thư mục gốc, chạy [Setup-BlueMoon.bat](../Setup-BlueMoon.bat) sau khi clone hoặc pull, rồi mở [Start-BlueMoon.bat](../Start-BlueMoon.bat). Truy cập [Blue Moon](http://127.0.0.1:5181). Dùng [Stop-BlueMoon.bat](../Stop-BlueMoon.bat) trước khi chạy Setup lần tiếp theo.

Xem [mục 9 trong README](../README.md#9-chạy-dự-án-local) để cài công cụ, cấu hình Stripe tùy chọn và sao lưu dữ liệu trong `.bluemoon/data`. Các lệnh bên dưới dành cho trường hợp chạy thủ công.

## Chạy với API

```powershell
npm.cmd run dev
```

Mở [ứng dụng](http://localhost:5173). Mặc định frontend gọi `http://localhost:8081/api/v1`. Để đổi địa chỉ, tạo `.env.local` theo [.env.example](.env.example), sửa `VITE_API_BASE_URL` rồi khởi động lại Vite. Không đặt mật khẩu hay khóa bí mật trong các biến `VITE_*`.

Backend dùng Java 17, Gradle, PostgreSQL. Kiểm tra cơ sở dữ liệu đã có schema và tài khoản quản trị. [schema.sql](../schema.sql) chỉ tạo sẵn vai trò. Cấu hình kết nối và JWT trong môi trường tiến trình backend. Đã kiểm tra PostgreSQL 19 với JDBC mặc định. Chỉ chạy schema.sql trên cơ sở dữ liệu thử trống.

Ví dụ trong thư mục `bluemoon/backend`, sau khi đã đặt `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` và chọn đúng tên database thử nghiệm.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/bluemoon'
$env:SERVER_PORT = '8081'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173'
$env:SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE = '10MB'
$env:SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE = '11MB'
.\gradlew.bat bootRun
```

Đăng nhập bằng email và mật khẩu. Ứng dụng lưu cặp token trong `sessionStorage` của tab theo địa chỉ API. Chỉ lưu email vào `localStorage` khi người dùng chọn ghi nhớ. Sau khi đăng nhập, vai trò lấy từ `/auth/me`. Token làm mới được thay theo phản hồi backend.

## Luồng kiểm tra tích hợp phần A

1. Admin đăng nhập, mở trang tài khoản, tạo Manager, khóa/mở tài khoản và thử Manager truy cập trang Admin.
2. Manager đăng nhập, mở danh sách tòa nhà, tạo tòa, căn hộ và mã mời. Kiểm tra căn trùng, diện tích sai và ràng buộc xóa.
3. Resident dùng mã mời đăng ký, đăng nhập, mở căn hộ của mình, sửa hồ sơ và đổi mật khẩu. Thử mã đã dùng và mở URL sai quyền.
4. Manager gửi thông báo cho cư dân. Cư dân xem, đánh dấu đã đọc.
5. Cư dân tạo yêu cầu sửa chữa. Manager nhận việc, cập nhật kết quả. Cư dân kiểm tra lại.
6. Admin/Manager kiểm tra nhật ký theo phạm vi tài khoản. Thử trên máy tính và điện thoại.

## Luồng kiểm tra phần B

1. Mở Tổng quan, chọn Loại phí, khai báo lịch sử giá và ghi chỉ số theo căn, kỳ.
2. Lập nháp theo căn hoặc tòa, kiểm tra các dòng phí, điều chỉnh và phát hành. Khi lưu nháp, chỉ số của căn trong kỳ bị khóa.
3. Cư dân mở Hóa đơn, chọn Thanh toán. Dùng chứng từ để thử duyệt bằng Manager hoặc thử Checkout với Stripe test và webhook của backend.
4. Đối chiếu lịch sử, công nợ, tổng quan và ba báo cáo. Demo chỉ đọc dùng A101 đã trả 200.000 ₫ trên 500.000 ₫. Chọn tòa trong Báo cáo khi dùng Manager.

Công nợ tổng hợp theo căn và tòa, chưa lọc theo kỳ. Số dư hóa đơn chỉ trừ khoản thành công. Backend giới hạn khoản mới theo cả giao dịch đang chờ. Xem B2–B5 và B7 trong kế hoạch trước khi nghiệm thu.

## Kiểm tra mã

```powershell
npm.cmd run lint
npm.cmd test
npm.cmd run build
$env:BROWSER_CHANNEL = 'chrome'
npm.cmd run test:e2e
```

Build chạy kiểm tra kiểu trước khi tạo `dist/`. Playwright dùng Chrome đã cài nếu đặt `BROWSER_CHANNEL` như trên. Có thể dùng Chromium của Playwright bằng cách bỏ biến này và chạy `npx.cmd playwright install chromium`. Bộ kiểm thử trình duyệt tự mở hoặc dùng lại cổng 5174, kiểm tra dữ liệu mẫu và điều hướng theo vai trò. Kiểm thử API thật cần môi trường thử riêng.

## Giới hạn hiện tại

- Backend chưa trả `linkId` của quan hệ cư trú, nên chưa thể kết thúc cư trú từ bản ghi hiện có.
- Danh sách nhân sự phân công sửa chữa phụ thuộc API tra cứu tài khoản. Manager có thể tự nhận yêu cầu.
- Form gửi thông báo chọn các tài khoản cư dân đang truy cập được.
- Quên mật khẩu mở hướng dẫn liên hệ ban quản lý. Backend chưa có API đặt lại qua email.
- Các phần A vẫn cần review và nghiệm thu theo checklist trong kế hoạch.
