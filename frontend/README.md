# Blue Moon · Frontend

Frontend Blue Moon bằng React, TypeScript và Vite. **Bản hiện tại chỉ triển khai phần A** gồm layout và thành phần chung, tài khoản, phân quyền, tòa nhà, căn hộ, cư dân, thông báo, sửa chữa và nhật ký. Phần B gồm phí, chỉ số, hóa đơn, thanh toán, công nợ, báo cáo và dashboard chưa được triển khai trong bản này. Xem [kế hoạch](../docs/FRONTEND_PLAN.md) và [bảng API Spring Boot](../docs/FRONTEND_API.md).

## Chạy thử tại máy

Mở terminal trong `bluemoon/frontend`. Bản này đã chạy với Node.js 24 và npm 11 trên Windows.

```powershell
npm.cmd ci
npm.cmd run demo
```

Mở [bản xem thử](http://localhost:5174) rồi chọn Quản trị viên, Ban quản lý hoặc Cư dân. Chế độ này sử dụng dữ liệu mẫu chỉ đọc trong trình duyệt. Đăng xuất để đổi vai trò. Không nhập thông tin thật ở chế độ xem thử.

## Chạy với API

```powershell
npm.cmd run dev
```

Mở [ứng dụng](http://localhost:5173). Mặc định frontend gọi `http://localhost:8081/api/v1`. Để đổi địa chỉ, tạo `.env.local` theo [.env.example](.env.example), sửa `VITE_API_BASE_URL` rồi khởi động lại Vite. Không đặt mật khẩu hay khóa bí mật trong các biến `VITE_*`.

Backend dùng Java 17, Gradle, PostgreSQL. Kiểm tra cơ sở dữ liệu đã có schema và tài khoản quản trị. [schema.sql](../schema.sql) chỉ tạo sẵn vai trò. Cấu hình kết nối và JWT trong môi trường tiến trình backend. Trong lần thử tích hợp, PostgreSQL báo lỗi chuyển chuỗi sang cột `inet` với cấu hình JDBC mặc định, và lỗi suy luận kiểu tham số của các bộ lọc rỗng khi chỉ đặt `stringtype=unspecified`. Nhóm có thể tái hiện môi trường thử cục bộ bằng tùy chọn JDBC `preferQueryMode=simple`. Cần kiểm tra lại ánh xạ Java trước khi triển khai chính thức.

Ví dụ trong thư mục `bluemoon/backend`, sau khi đã đặt `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` và chọn đúng tên database thử nghiệm.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/bluemoon?preferQueryMode=simple'
$env:SERVER_PORT = '8081'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173'
$env:SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE = '10MB'
$env:SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE = '11MB'
.\gradlew.bat bootRun
```

Đăng nhập bằng email và mật khẩu. Ứng dụng lưu cặp token trong `sessionStorage` của tab theo địa chỉ API. Chỉ lưu email vào `localStorage` khi người dùng chọn ghi nhớ. Sau khi đăng nhập, vai trò lấy từ `/auth/me`. Token làm mới được thay theo phản hồi backend.

## Luồng kiểm tra tích hợp phần A

1. Admin đăng nhập vào trang tài khoản, tạo Manager, khóa/mở tài khoản và thử Manager truy cập trang Admin.
2. Manager đăng nhập vào danh sách tòa nhà, tạo tòa, căn hộ và mã mời. Kiểm tra căn trùng, diện tích sai và ràng buộc xóa.
3. Resident dùng mã mời đăng ký, đăng nhập vào căn hộ của mình, sửa hồ sơ và đổi mật khẩu. Thử mã đã dùng và mở URL sai quyền.
4. Manager gửi thông báo cho cư dân. Cư dân xem, đánh dấu đã đọc.
5. Cư dân tạo yêu cầu sửa chữa. Manager nhận việc, cập nhật kết quả. Cư dân kiểm tra lại.
6. Admin/Manager kiểm tra nhật ký theo phạm vi tài khoản. Thử trên máy tính và điện thoại.

Phần B sẽ bổ sung dashboard và các chức năng tài chính theo [kế hoạch 2 người](../docs/FRONTEND_PLAN.md). Các đường dẫn phần B hiện trả trang 404.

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
