# Kiểm thử Blue Moon

Dùng [Setup và Start](../README.md#9-chạy-dự-án-local) rồi mở [ứng dụng](http://127.0.0.1:5181). Database mới có 15 tài khoản, gồm 1 Admin, 2 Manager và 12 Resident. Mật khẩu mẫu là `MoonTest!2026`, chỉ dùng ở localhost. Mật khẩu đã đổi trên máy cũ không bị đặt lại.

## Tài khoản

| Vai trò hoặc căn | Tòa A | Tòa B |
| --- | --- | --- |
| Manager | ma@example.test | mb@example.test |
| 101 | ra@example.test | rb@example.test |
| 102 | ra102@example.test | rb102@example.test |
| 103 | ra103@example.test | rb103@example.test |
| 104 | ra104@example.test | rb104@example.test |
| 105 | ra105@example.test | rb105@example.test |
| 106 | ra106@example.test | rb106@example.test |

Admin dùng `admin@example.test`. Mỗi cư dân mẫu là chủ hộ đại diện của một căn 60 m² tại tầng 1. A101 và B101 giữ email cũ. Nếu chỉ thấy 5 tài khoản, xem [bổ sung dữ liệu](DATABASE_GUIDE.md#bổ-sung-10-cư-dân).

## Kiểm tra nhanh

1. Đăng nhập Admin. Kiểm tra phân trang và đủ 15 tài khoản trên bộ mẫu mới. Đăng xuất trước khi chuyển vai trò hoặc dùng một tab riêng cho từng người.
2. Đăng nhập Manager A rồi B. Mỗi người thấy 6 căn ở đúng tòa của mình. Không dùng mã căn A101 thay cho UUID khi gọi API.
3. Đăng nhập A102. Kiểm tra trang căn hộ, số dư 0 và danh sách hóa đơn trống. Thử xem chi tiết hóa đơn A101 và B101 bằng URL của quản lý đã thay tiền tố thành `/me/invoices/`. Backend phải từ chối ngay cả khi hai căn cùng tòa.
4. Mở B101 bằng Manager B. Kiểm tra nháp, điều chỉnh có lý do và phát hành nếu cần. Thử sửa chỉ số sau khi lập, backend phải từ chối.
5. Muốn thử lập theo tòa, ghi chỉ số cho **từng căn chưa có hóa đơn** trong kỳ. Các căn 102–106 mới chưa có chỉ số. Kiểm tra giá hiệu lực cho tất cả phí tự động trước khi lập.

## Đối soát trên database mới

A101 ở tháng khởi tạo có phí quản lý 60 × 5.000, phí cố định 50.000 và điện (150 − 100) × 3.000, tổng 500.000 ₫. B101 có cùng tổng ở dạng nháp. Đơn giá mẫu hiệu lực 12 tháng. Không áp số liệu này cho database đã có lịch sử.

| Bước A101 | Đã trả | Còn nợ | Có thể gửi thêm |
| --- | ---: | ---: | ---: |
| Phát hành | 0 | 500.000 | 500.000 |
| Cư dân gửi chứng từ 200.000 | 0 | 500.000 | 300.000 |
| Manager A duyệt | 200.000 | 300.000 | 300.000 |
| Tạo Checkout 300.000 | 200.000 | 300.000 | 0 |
| Webhook thành công | 500.000 | 0 | 0 |

Dùng chứng từ giả PNG, JPEG, WebP hoặc PDF không rỗng, tối đa 10 MiB. Kiểm tra Manager B không thể duyệt khoản của A, không dùng lại chứng từ, từ chối cần lý do. Không có Stripe thì dùng một chứng từ mới để trả phần còn lại. Xem [Stripe](STRIPE_GUIDE.md) và [SQL đối chiếu](DATABASE_GUIDE.md).

## Thẻ Stripe giả lập

Chọn hóa đơn đã phát hành còn hạn mức thanh toán. Ghi lại số còn nợ trước khi thử.

Chỉ dùng [thẻ thử nghiệm của Stripe](https://docs.stripe.com/testing) trong sandbox. Tại Checkout, chọn thanh toán bằng thẻ, nhập hạn dùng trong tương lai (ví dụ `12/34`), CVC `123` và tên giả nếu được hỏi. Giữ các trường này hợp lệ kể cả khi thử lỗi hết hạn hoặc sai CVC. Số thẻ quyết định lỗi mô phỏng.

| Tình huống | Số thẻ | Kết quả mong đợi |
| --- | --- | --- |
| Visa thành công | `4242 4242 4242 4242` | Thanh toán thành công |
| Ngân hàng từ chối | `4000 0000 0000 0002` | `generic_decline` |
| Không đủ tiền | `4000 0000 0000 9995` | `insufficient_funds` |
| Thẻ hết hạn | `4000 0000 0000 0069` | `expired_card` |
| Sai CVC | `4000 0000 0000 0127` | `incorrect_cvc` |
| Xác thực 3D Secure | `4000 0000 0000 3220` | Thử lần lượt từ chối và hoàn tất xác thực trên màn hình mô phỏng. Chỉ lần hoàn tất mới được ghi nhận tiền. |

Thử các ca lỗi trước, sau đó đổi sang thẻ thành công ngay trong cùng phiên nếu Checkout cho phép. Sau mỗi lần bị từ chối, công nợ phải giữ nguyên. Sau khi webhook thành công, số nợ chỉ giảm một lần đúng bằng số tiền đã trả, kể cả khi tải lại trang. Xem [cách đối chiếu webhook](STRIPE_GUIDE.md#thẻ-stripe-giả-lập).

## Kiểm thử tự động

Tại `frontend` sau Setup, chạy trong CMD:

```cmd
npm run lint
npm test
npm run build
set "BROWSER_CHANNEL=chrome"
npm run test:e2e
```

Playwright dùng demo cổng 5174, cần Chrome hoặc Chromium tương ứng. Các bài này không chứng minh webhook đã chạy.

Tại `backend`, dùng `gradlew.bat test` với JDK 17 hoặc thêm `-PblueMoonJdk=21` nếu dùng JDK 21. Test Spring cần database PostgreSQL thử riêng đã chạy schema và các biến `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` trong terminal đó. BAT chỉ truyền các giá trị này cho tiến trình backend. [FinancePostgresTests](../backend/src/test/java/com/ducvm/backend/FinancePostgresTests.java) chạy trong transaction rollback và giả lập StripeGateway. Không dùng database sản xuất.
