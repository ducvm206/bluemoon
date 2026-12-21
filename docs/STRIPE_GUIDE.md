# Thanh toán Stripe Test trên localhost

Ứng dụng dùng Checkout chuyển hướng. Backend gọi Stripe bằng khóa thử nghiệm, frontend chỉ mở URL trả về. Không cần publishable key trong Vite. Có thể dùng thanh toán thủ công nếu không có Stripe.

## Máy mới

1. Cài [Stripe CLI](https://docs.stripe.com/cli/install) vào PATH, `C:\stripe\stripe.exe` hoặc khai báo `BLUEMOON_STRIPE_CLI` trong `.env` ở gốc repo.
2. Chọn sandbox trong Stripe Dashboard, lấy khóa bí mật có tiền tố `sk_test_`. Dùng cùng sandbox cho CLI và backend. Thành viên nên dùng sandbox độc lập để tránh nhận sự kiện của nhau.
3. Nếu chưa đăng nhập CLI, dừng dự án, chạy `Setup-BlueMoon.bat -Stripe`, xác nhận trên trình duyệt rồi nhập khóa khi được hỏi. Nếu CLI đã đăng nhập đúng sandbox, dùng `Setup-BlueMoon.bat` và `Start-BlueMoon.bat -ResetStripeKey` để lưu khóa mà không gọi lại login.
4. Chạy `Start-BlueMoon.bat`. Khóa được mã hóa tại `%LOCALAPPDATA%\BlueMoon\stripe-test.dpapi`. Script lấy webhook secret từ CLI. Khi mất kết nối hoặc thiếu khóa, kiểm tra cảnh báo trong CMD. Không chạy thêm listener thứ hai.

Lệnh listener mà script sử dụng:

```cmd
stripe listen --all-snapshot --forward-to http://127.0.0.1:8081/api/v1/payments/stripe/webhook
```

Muốn thử khi không có Stripe, Stop rồi chạy `Start-BlueMoon.bat -NoStripe`. Khi đổi sandbox, đăng nhập lại CLI và đổi khóa, sau đó khởi động lại backend. Không chia sẻ ảnh có `whsec_`, khóa bí mật hoặc mã đăng nhập.

## Kiểm tra trọn luồng

Trên bộ mẫu mới, mở [Blue Moon](http://127.0.0.1:5181), đăng nhập A101, chọn hóa đơn đã phát hành và nhập số nguyên VND trong hạn mức. Dùng [thẻ thử nghiệm Stripe](https://docs.stripe.com/testing) 4242 4242 4242 4242, ngày hết hạn trong tương lai và CVC ba chữ số. Không nhập thông tin thẻ thật.

| Bước | Dấu hiệu |
| --- | --- |
| Tạo Checkout | POST /payments/checkout-session tạo PENDING, lưu paymentId và invoiceId theo tab, chuyển tới Stripe |
| Hoàn tất | CLI nhận checkout.session.completed, HTTP 200. Backend kiểm tra chữ ký, phiên, số tiền, tiền tệ và trạng thái |
| Đối soát | Giao dịch SUCCEEDED, hóa đơn PARTIALLY_PAID hoặc PAID. Đối chiếu cả dashboard và [truy vấn SQL](DATABASE_GUIDE.md#sql-đối-chiếu-chỉ-đọc) |

Trang success và cancel kiểm tra qua API, không tự xác nhận tiền. Giữ cùng tab và tài khoản. Nếu mất ngữ cảnh, vào lịch sử thanh toán. Frontend kiểm tra lại có giới hạn khi PENDING. Trở về từ Checkout có thể vẫn giữ chỗ cho đến khi phiên hết hạn.

## Thẻ Stripe giả lập

Chỉ dùng [thẻ thử nghiệm của Stripe](https://docs.stripe.com/testing) trong sandbox. Tại Checkout, chọn thanh toán bằng thẻ, nhập hạn dùng trong tương lai (ví dụ `12/34`), CVC `123` và tên giả nếu được hỏi. Giữ các trường này hợp lệ kể cả khi thử lỗi hết hạn hoặc sai CVC. Số thẻ quyết định lỗi mô phỏng.

| Tình huống | Số thẻ | Kết quả mong đợi |
| --- | --- | --- |
| Visa thành công | `4242 4242 4242 4242` | Thanh toán thành công |
| Ngân hàng từ chối | `4000 0000 0000 0002` | `generic_decline` |
| Không đủ tiền | `4000 0000 0000 9995` | `insufficient_funds` |
| Thẻ hết hạn | `4000 0000 0000 0069` | `expired_card` |
| Sai CVC | `4000 0000 0000 0127` | `incorrect_cvc` |
| Xác thực 3D Secure | `4000 0000 0000 3220` | Thử lần lượt từ chối và hoàn tất xác thực trên màn hình mô phỏng. Chỉ lần hoàn tất mới được ghi nhận tiền. |

### Đối chiếu kết quả

- **Thẻ bị từ chối hoặc xác thực thất bại.** Checkout có thể hiển thị thông báo chung. Xem chi tiết lần thử trong Stripe Dashboard để đối chiếu mã lỗi. Giao dịch Blue Moon có thể vẫn là `PENDING` khi phiên cho phép thử lại. Công nợ phải giữ nguyên.
- **Người dùng bỏ dở.** Trở về Blue Moon trước khi trả tiền. Kiểm tra công nợ không giảm. Khi backend nhận `checkout.session.expired` cho phiên đang chờ, giao dịch chuyển sang `FAILED` và giải phóng hạn mức.
- **Thanh toán thành công.** Thử trả 200.000 đ trên hóa đơn còn nợ 500.000 đ, kiểm tra còn 300.000 đ và trạng thái `PARTIALLY_PAID`. Mở phiên mới trả nốt 300.000 đ, kiểm tra `PAID` và dư nợ 0 đ. Mỗi phiên thành công chỉ được trừ tiền một lần.

## Nếu đã trả nhưng vẫn PENDING

1. Đừng thanh toán lại. Đối chiếu đúng sandbox, phiên Checkout và giao dịch nội bộ. Kiểm tra CLI còn chạy và backend lắng nghe cổng 8081.
2. Xem sự kiện trong Stripe Dashboard và bảng dưới đây. HTTP 200 của payment_intent.created chỉ chứng minh sự kiện đó đã tới. Hãy tìm checkout.session.completed hoặc checkout.session.async_payment_succeeded cho đúng phiên.
3. Nếu chữ ký lỗi, kiểm tra listener và backend có dùng cùng webhook secret không. Khởi động lại listener không bảo đảm phát lại sự kiện cũ. Nếu mất sự kiện, cần đối soát theo quy trình của nhóm trước khi xử lý lại. Không sửa trực tiếp trạng thái thanh toán.
4. Kiểm tra [StripeGatewayImpl](../backend/src/main/java/com/ducvm/backend/service/impl/StripeGatewayImpl.java), [PaymentServiceImpl](../backend/src/main/java/com/ducvm/backend/service/impl/PaymentServiceImpl.java) và [Payments.tsx](../frontend/src/features/payments/Payments.tsx).

```sql
SELECT p.id, p.amount, p.status, e.event_type, e.processing_status, e.received_at
FROM payments p
LEFT JOIN stripe_webhook_events e
  ON e.payload->>'sessionId' = p.stripe_checkout_session_id
WHERE p.method = 'STRIPE'
ORDER BY p.created_at DESC, e.received_at DESC;
```
