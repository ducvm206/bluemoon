# Nhật ký bàn giao

Đây là bản tóm tắt công việc đã kiểm tra, không phải bản sao hội thoại. Dữ liệu từng máy có thể khác nhau. Khi tiếp tục, xem `git status --short --branch`, `git log -1 --oneline` và [bối cảnh](PROJECT_CONTEXT.md).

## Mốc nền tảng và nghiệp vụ tài chính

- Người A xây dựng đăng nhập, phân quyền, quản lý tài khoản, tòa, căn, cư dân, thông báo, sửa chữa và nhật ký. Người B đã ghép dashboard, phí, chỉ số, hóa đơn, thanh toán, công nợ và ba báo cáo CSV.
- Tích hợp PostgreSQL đã phát hiện và sửa lỗi ép kiểu inet, tham số ngày của truy vấn, tổng nợ cư dân dùng nhầm mã tòa, lịch sử giao dịch sau kết thúc cư trú và số tiền Stripe có phần lẻ.
- Các lần kiểm thử trước ghi nhận 17 Vitest, 3 kịch bản Playwright demo và 3 test backend đạt. Đây là kết quả của mốc trước. Kiểm tra lại phần liên quan khi thay đổi code.
- Trên máy phát triển, A101 từng có hóa đơn 500.000 ₫, đã duyệt thủ công 200.000 ₫ và thu 300.000 ₫ qua Stripe Test. Sự kiện cũ phải xử lý lại trên localhost. Lần tiếp theo, hóa đơn 550.000 ₫ được thanh toán tự động qua listener dùng --all-snapshot, PostgreSQL ghi PROCESSED, SUCCEEDED và PAID. Không giả định máy mới có các giao dịch này.

## Mốc chuẩn hóa môi trường Windows

Đã thêm ba file BAT và các script PowerShell, tách dữ liệu khỏi backend/build, hỗ trợ Stripe tùy chọn, cài npm theo lockfile và build Gradle. Đã thử setup mới trên đường dẫn có khoảng trắng, chạy lại Setup, khởi động và dừng. Bản sao database cũ giữ nguyên hóa đơn, giao dịch và mã băm tệp chứng từ. [README](../README.md#9-chạy-dự-án-local) là hướng dẫn cài đặt hiện hành.

## Mốc bổ sung 10 cư dân và tài liệu

- Thêm A102–A106 và B102–B106. Mỗi cư dân có tài khoản riêng, một hồ sơ và một liên kết chủ hộ. Xem [danh sách đăng nhập](TESTING_GUIDE.md#tài-khoản).
- Máy mới chạy seed gốc qua psql. Máy đã có dữ liệu dùng tùy chọn `-AddResidents`. Script bổ sung chạy lặp không tạo bản ghi trùng và không tự tạo giao dịch.
- Đã chạy trên PostgreSQL 19 với database trống và database có sẵn. Database trống có 15 tài khoản, 12 cư dân, 12 căn, 2 hóa đơn và 0 giao dịch. Database đang sử dụng vẫn có 4 hóa đơn, 5 giao dịch sau khi chạy bổ sung hai lần. Đăng nhập API cho 10 tài khoản mới đều thành công, mỗi người chỉ thấy đúng căn của họ trên dashboard và mỗi Manager thấy 6 căn.

## Việc còn mở

- Đối chiếu B1–B7 trong [kế hoạch](FRONTEND_PLAN.md) với code trước khi nhận việc. Ví dụ, còn thiếu thao tác đóng khoảng giá vô thời hạn, lọc kỳ cho công nợ, hạn mức thanh toán sau giữ chỗ và thống nhất hiển thị nháp cho cư dân. B5 đã có sửa và kiểm thử hồi quy.
- Luồng Stripe thành công đã được kiểm chứng trên sandbox. Các trường hợp hủy, chậm, nhấn lặp và phát lại cùng sự kiện cần phân biệt kết quả mô phỏng với thử nghiệm trực tiếp.
- Dữ liệu của demo Vite tách khỏi seed PostgreSQL. Khi đổi seed, đồng bộ kiểm tra trong Setup và tài liệu. Nếu thay đổi cấu trúc bảng, chuẩn bị migration cho database đã có dữ liệu.

Khi ghi mốc mới, thêm mục mô tả thay đổi, cách tái hiện, dữ liệu sử dụng, kiểm thử đã chạy và giới hạn. Không ghi thông tin bí mật.

## Duyệt hàng loạt và tra cứu theo mã hộ

- Mở Hóa đơn, lọc kỳ và mã hộ. Chọn từng dòng hoặc cả trang rồi bấm **Duyệt đã chọn**. **Duyệt toàn bộ** lấy mọi hóa đơn nháp khớp bộ lọc trên tất cả các trang. Kiểm tra danh sách và tổng tiền trước khi phát hành.
- Trong Thanh toán, chỉ quản lý được duyệt khoản thủ công đang chờ. Kiểm tra chứng từ từng khoản trước khi xác nhận. API thanh toán bổ sung `apartmentNumber`, cần chạy backend mới để tìm theo mã hộ.
- Giao diện tải các trang theo bộ lọc, tìm theo một phần mã hộ và gọi API duyệt từng mục tuần tự. Nếu có lỗi, kiểm tra các mục chưa xác nhận trước khi thử lại. Các mục đã thành công vẫn giữ kết quả.
- Chỉ số điện nước lấy danh sách từ căn hộ, kể cả căn chưa ghi. Thử chọn A102 trong kỳ chưa lập hóa đơn rồi bấm **Ghi chỉ số**. Báo cáo xuất CSV theo kết quả tìm kiếm.
- Bộ 21 kiểm thử Vitest đã đạt, gồm bốn ca mới trong [management.test.tsx](../frontend/src/test/management.test.tsx) dùng dữ liệu giả lập. Backend đã biên dịch. Chưa duyệt hàng loạt trên PostgreSQL thật.
