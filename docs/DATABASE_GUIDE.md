# PostgreSQL của Blue Moon

Mỗi bản clone dùng cụm PostgreSQL riêng. [Setup](../scripts/Setup-BlueMoon.ps1) tìm công cụ PostgreSQL, tạo cụm mới hoặc sao chép cụm cũ, kiểm tra rồi dừng. [Start](../scripts/Start-BlueMoon.ps1) mở cổng và chạy ứng dụng. Không chạy hai bản clone trên cùng các cổng mặc định.

| Mục | Vị trí tính từ gốc repo |
| --- | --- |
| Dữ liệu thật | `.bluemoon/data/db` |
| Chứng từ theo storage key | `.bluemoon/data/proofs` |
| Mật khẩu PostgreSQL cục bộ | `.bluemoon/data/pw` |
| JWT đã mã hóa theo tài khoản Windows | `.bluemoon/data/jwt.dpapi` |
| Log PostgreSQL | `.bluemoon/data/postgres.log` |
| Cấu trúc, dữ liệu ban đầu | [schema.sql](../schema.sql), [seed.sql](../database/seed.sql) |
| Dữ liệu cũ trước khi chuyển | `backend/build/it` nếu máy đã dùng script cũ |

### Bổ sung 10 cư dân

Máy mới tự nhận đủ dữ liệu. Máy cũ đang có 5 tài khoản mẫu có thể chạy từ CMD ở thư mục gốc:

```cmd
Stop-BlueMoon.bat
Setup-BlueMoon.bat -AddResidents
Start-BlueMoon.bat
```

Setup thông thường giữ nguyên database cũ. Tham số trên chỉ bổ sung [seed-residents.sql](../database/seed-residents.sql) vào database có sẵn. Mỗi căn mới A102–A106, B102–B106 có một tài khoản, hồ sơ và liên kết chủ hộ. Không tự lập chỉ số hoặc hóa đơn cho các căn mới.

Script nhận diện tòa bằng tên A/B và liên kết đang hoạt động của ra@example.test, rb@example.test tại A101, B101. Các liên kết bổ sung đã khớp sẽ được bỏ qua. Nếu dữ liệu gốc đã đổi, căn hoặc email bị chiếm, script dừng và hoàn tác toàn bộ lần bổ sung. Kiểm tra xung đột trước khi thử lại, không xóa tài khoản để ép chạy.

[Seed gốc](../database/seed.sql) dành riêng cho database trống và dùng lệnh `\ir` của psql. Không dán toàn bộ file đó vào pgAdmin hoặc chạy lại trên dữ liệu hiện có.

### Kết nối pgAdmin 4

Sau khi Start, chọn **Servers → Register → Server**. Đặt tên BlueMoon. Trong Connection chọn host `127.0.0.1`, port `55481`, maintenance database `postgres`, username `it`. Xem mật khẩu tại file `.bluemoon/data/pw` trên máy, không gửi nội dung file cho người khác.

Mở **Databases → postgres → Schemas → public → Tables**. Chọn bảng và **View/Edit Data → All Rows** hoặc mở Query Tool. Nếu có nhiều server, kiểm tra `SHOW data_directory;` trước khi thao tác. Cổng 5432 thường là PostgreSQL hệ thống.

### SQL đối chiếu chỉ đọc

```sql
-- Mỗi tòa có 6 cư dân trên bộ mẫu mới.
SELECT b.name, a.apartment_number, u.email, u.status, ar.is_primary
FROM apartment_residents ar
JOIN residents r ON r.id = ar.resident_id
JOIN users u ON u.id = r.user_id
JOIN apartments a ON a.id = ar.apartment_id
JOIN buildings b ON b.id = a.building_id
WHERE ar.end_date IS NULL
ORDER BY b.name, a.apartment_number;

-- Dòng tiền theo hóa đơn, không cộng giao dịch đang chờ hoặc bị từ chối.
SELECT a.apartment_number, i.billing_period, i.status, i.total_amount,
       COALESCE(SUM(p.amount) FILTER (WHERE p.status = 'SUCCEEDED'), 0) AS paid,
       i.total_amount - COALESCE(SUM(p.amount) FILTER (WHERE p.status = 'SUCCEEDED'), 0) AS remaining
FROM invoices i
JOIN apartments a ON a.id = i.apartment_id
LEFT JOIN payments p ON p.invoice_id = i.id
GROUP BY i.id, a.apartment_number
ORDER BY i.billing_period DESC, a.apartment_number;
```

Truy vấn thứ hai có cả nháp. Khi đối chiếu công nợ, chỉ xét ISSUED, PARTIALLY_PAID, OVERDUE còn dư dương.

### Sao lưu và chuyển máy

- Sao lưu nhanh trên cùng máy bằng cách Stop, chép toàn bộ `.bluemoon/data` ra ngoài repo và kiểm tra bản sao. Bản vật lý cần đúng phiên bản chính PostgreSQL. Không sửa trực tiếp các file trong db.
- Để chuyển dữ liệu sang máy khác, ưu tiên Backup định dạng Custom trong pgAdmin khi DB đang chạy và không có thao tác ghi. Chép thêm thư mục proofs vì database chỉ lưu metadata. Restore vào database thử trống, kiểm tra tài khoản, hóa đơn và chứng từ trước khi chuyển sang dùng. Không phục hồi đè database đang dùng.
- Dùng Setup trên máy mới để tạo cấu hình riêng. Không mang khóa DPAPI từ máy cũ sang. Không đưa dump, chứng từ hay thư mục `.bluemoon` lên Git. Git bỏ qua thư mục này nhưng `git clean -fdx` có thể xóa nó.
