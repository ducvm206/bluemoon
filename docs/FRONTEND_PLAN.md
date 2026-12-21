# Kế hoạch triển khai frontend Blue Moon

**Mục tiêu bàn giao phần A** là chạy được luồng Admin tạo Manager, Manager tạo tòa/căn và mã mời, cư dân đăng ký, xem căn hộ, nhận thông báo và gửi yêu cầu sửa chữa.

**Mục tiêu demo tích hợp sau khi B hoàn thành** là thu đủ tiền cho một hóa đơn qua hai lần thanh toán. Quản lý lập và phát hành hóa đơn. Cư dân chuyển khoản một phần rồi gửi chứng từ. Sau khi quản lý duyệt, cư dân trả phần còn lại qua Stripe thử nghiệm. Sau mỗi lần xác nhận, nhóm đối chiếu số liệu giữa chi tiết hóa đơn, công nợ và báo cáo thu phí.

Kế hoạch dựa trên `README(1).md` ở thư mục làm việc, [README của repo](../README.md) và mã nguồn tại `2d197a8`. Dùng mục 16 của README trong repo cho các quyết định nghiệp vụ và mục 14 cho nghiệm thu. Kế hoạch này phân công riêng cho **2 người code frontend**, thay cho cách chia 6 thành viên ở mục 10 của README. Các mã UC theo mục 4 của `Bluemoon 1.md`. Khi ví dụ API khác mã Java, [bảng API dành cho frontend](FRONTEND_API.md) ghi cách gọi theo mã hiện có.

**Tiến độ triển khai.** Đã ghép giao diện phần B vào phần A. Hai dashboard là trang đầu sau đăng nhập. Demo chỉ đọc dùng A101 ở bước đã duyệt 200.000 đ. Các ô nghiệm thu vẫn cần kiểm tra với backend.

Người A tiếp tục rà soát các chức năng hiện có. Người B kiểm tra các module tài chính trên nền tảng chung. Không cần khởi tạo lại ứng dụng hoặc viết lại các chức năng đã có. Các ô bên dưới dùng để xác nhận từng phần sau khi người phụ trách rà soát và người còn lại review. Kiểm thử tự động đã chạy không thay thế nghiệm thu nghiệp vụ. Do chưa có tên và lịch làm việc cụ thể, tài liệu dùng Người A và Người B, các mốc thể hiện thứ tự phụ thuộc.

## 1. Thứ tự triển khai

| Mốc | Việc cần làm | Điều kiện qua mốc |
| --- | --- | --- |
| M0 · Nền tảng | Rà soát ứng dụng, khung giao diện, API client, dữ liệu mẫu và kết nối hiện có | Chạy được tại `localhost:5173`, hiển thị đúng dữ liệu thành công, lỗi và phân trang từ cùng một client |
| M1 · Phiên đăng nhập · UC-01 | Đăng nhập, lấy vai trò, bảo vệ đường dẫn, quản trị tài khoản, đăng ký bằng mã mời | Admin tạo Manager. Cả ba vai trò đến đúng trang tổng quan với tài khoản thử. Xác nhận luồng cấp mã thật ở M2 |
| M2 · Dữ liệu tính phí · UC-02, UC-03 | Làm song song tòa nhà, căn hộ, cư dân và loại phí, đơn giá. Ghép form chỉ số sau khi có bộ chọn căn hộ | Cư dân đăng ký bằng mã mới, thấy đúng căn hộ. Quản lý nhập đủ chỉ số và có đơn giá hiệu lực cho kỳ mẫu |
| M3 · Hóa đơn · UC-04, UC-05 | Tạo nháp, kiểm tra chi tiết, điều chỉnh, phát hành, tra cứu. Tích hợp hai dashboard | Cư dân xem đúng từng khoản và hạn trả. Không tạo trùng căn hộ/kỳ. Cư dân căn khác bị từ chối truy cập |
| M4 · Thu tiền · UC-06 | Làm hai phương thức song song trên cùng màn hình chọn số tiền. Nối lịch sử và duyệt chứng từ | Trả một phần rồi trả hết. Thử từ chối, hủy, tải lại và webhook chậm. Số dư chỉ đổi sau xác nhận của backend |
| M5 · Đối soát và hỗ trợ · UC-07, UC-08 | Công nợ, báo cáo, CSV, thông báo, sửa chữa và nhật ký | Bảng và CSV khớp dữ liệu. Cư dân nhận thông báo, theo dõi được yêu cầu sau khi quản lý cập nhật |
| M6 · Nghiệm thu | Chạy 13 ca ở mục 5, thử trên điện thoại và máy tính, sửa lỗi và chuẩn bị dữ liệu demo | Ghi kết quả từng ca, nêu rõ ca bị chặn, hoàn tất kiểm thử và review chéo |

**Cách làm song song.** Sau M0, mỗi thành viên có thể dựng màn hình bằng dữ liệu mẫu theo DTO của mình. Sau M1, làm ngay hộp thư và nhật ký. Sau M2, nối sửa chữa và gửi thông báo. Sau M3, dùng hóa đơn đã phát hành để thử công nợ trước khi có thanh toán. M5 là lúc đối soát các luồng này với dữ liệu thật.

## 2. Phân công cho 2 người

| Người | Phạm vi chính | File và thư mục phụ trách |
| --- | --- | --- |
| **Người A** | Nền tảng, giao diện chung, tài khoản, phân quyền, tòa nhà, căn hộ, cư dân, thông báo, sửa chữa và nhật ký | `app/`, `layouts/`, `components/`, `hooks/`, `lib/`, `services/`, `types/`, `styles.css`, `pages/auth/`, `pages/admin/`, `pages/manager/Property.tsx`, `pages/Support.tsx`, `features/residents/` |
| **Người B** | Phí, đơn giá, chỉ số, hóa đơn, thanh toán, công nợ, báo cáo và dashboard cho cả quản lý lẫn cư dân | `pages/manager/Fees.tsx`, `features/invoices/`, `features/payments/`, `pages/manager/Reports.tsx`, `pages/Dashboard.tsx` |
| **Cả hai** | Review chéo, kiểm thử tích hợp, responsive và nghiệm thu | `src/demo/preview.ts`, `src/test/`, `e2e/`, cấu hình và tài liệu. Báo nhau trước khi sửa cùng file |

Người B tập trung phần tính phí, thanh toán và đối soát có nhiều trạng thái và rủi ro sai số. Người A phụ trách nhiều màn hình CRUD và hỗ trợ, đồng thời giữ sự thống nhất của giao diện và hạ tầng chung.

### M0 · Rà soát nền tảng hiện có

- [ ] **Người A** kiểm tra router, phiên đăng nhập, phân quyền, menu, trang 403/404, API client, JSON, FormData và lỗi theo trường. Kiểm tra `VITE_API_BASE_URL` gồm `/api/v1`.
- [ ] **Người A** rà soát bảng, form, modal, xác nhận xóa, thành phần trạng thái và bố cục responsive. Duy trì phong cách giao diện đã thống nhất, dùng CSS và icon, không dùng ảnh tạo bằng AI.
- [ ] **Người B** xây dựng kiểu hóa đơn, thanh toán, tiền VND, kỳ và ngày tháng. Thống nhất với A bộ chọn tòa → căn hộ và phân trang. Đổi tòa xóa căn đã chọn, đổi bộ lọc quay về trang đầu.
- [ ] **Người B** chuẩn bị dữ liệu mẫu và số liệu đối soát A101 ở mục 5, xây dựng ba báo cáo CSV.
- [ ] **Cả hai** chạy lại frontend demo, frontend kết nối API, lint, typecheck, test và build. Ghi nhận chức năng có sẵn, lỗi thực tế và phần còn bị chặn.

Backend dùng [Gradle và Java 17](../backend/build.gradle). Trên Windows, làm theo [mục 9 của README](../README.md#9-chạy-dự-án-local). Setup khởi tạo PostgreSQL mới bằng [schema.sql](../schema.sql) và [seed.sql](../database/seed.sql), tạo JWT secret và giữ nguyên dữ liệu có sẵn. Stripe là tùy chọn. Khóa bí mật chỉ đặt ở backend.

Nhánh `feature/frontend-setup` là mốc bàn giao phần A. Mã tài chính của B chưa có trong mốc này. Sau khi ghép mốc này vào nhánh tích hợp của nhóm, hai người tạo nhánh theo từng nhóm chức năng. Người A review PR của B và Người B review PR của A. Không chia theo vai trò Manager/Resident vì hai vai trò dùng chung nhiều kiểu dữ liệu, màn hình và luồng hóa đơn.

## 3. Đầu việc và thứ tự ghép code

Các URL `/manage/*` dùng chung cho Admin và Manager, `/me/*` dành cho Resident. Người phụ trách mỗi nghiệp vụ chịu trách nhiệm cả màn hình quản lý và màn hình cư dân của nghiệp vụ đó. Backend quyết định quyền trên từng tài nguyên.

### Người A · Nền tảng, tài khoản và vận hành

- [ ] **M1 · Tài khoản và phân quyền** — Rà soát `/login`, `/register`, `/account`, `/me/profile`, `/admin/users` và chi tiết. Lấy quyền từ `/auth/me`, đăng ký cư dân qua mã mời, sửa hồ sơ, đổi mật khẩu, khóa/mở tài khoản. Thử mã hết hạn, mã dùng lại, tài khoản bị khóa và mở URL sai quyền. Phân biệt email liên hệ với email đăng nhập.
- [ ] **M2 · Dữ liệu chung cư** — Hoàn thiện `/manage/buildings`, `/manage/apartments`, `/manage/residents`, các trang chi tiết và `/me/apartment`. Kiểm tra số căn trùng trong tòa, diện tích dương và ràng buộc xóa. Tạo, sao chép mã mời, gắn cư dân, đại diện căn hộ và xem lịch sử. Hồ sơ tạo thủ công cần giữ `resident.id` để thử lại nếu gắn căn thất bại. Kết thúc cư trú phụ thuộc B1.
- [ ] **M2–M5 · Thông báo** — Rà soát hộp thư, đánh dấu đã đọc và form gửi thông báo. Chọn người nhận bằng `userId`, bỏ trùng và xác nhận số người trước khi gửi. Bàn giao cho B truy vấn và cơ chế làm mới số chưa đọc trên dashboard.
- [ ] **M2–M5 · Sửa chữa và nhật ký** — Hoàn thiện yêu cầu cư dân, quản lý nhận việc, cập nhật tiến độ, kết quả và các trạng thái `SUBMITTED`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`. Manager có thể tự nhận việc khi chưa có API nhân sự. Nhật ký lọc theo quyền và hiển thị thay đổi trước/sau.
- [ ] **M6 · Giao diện chung** — Rà soát sidebar, header, bảng, biểu mẫu, trạng thái tải/trống/lỗi và thao tác bằng bàn phím. Sửa phần dùng chung, B kiểm tra lại các màn hình tài chính.

### Người B · Tính phí, thu tiền và đối soát

- [ ] **M2 · Phí và chỉ số** — Hoàn thiện `/manage/fees`, lịch sử đơn giá và `/manage/readings`. Kiểm tra thời gian hiệu lực giá, giá chồng nhau, thiếu đơn giá, số âm, chỉ số giảm, trùng kỳ và sửa chỉ số sau khi lập hóa đơn. Đối chiếu phí cố định, theo diện tích và theo tiêu thụ.
- [ ] **M3 · Hóa đơn** — Hoàn thiện danh sách, tạo nháp theo căn/tòa, điều chỉnh có lý do, phát hành và chi tiết cho cả quản lý lẫn cư dân. Kiểm tra trùng căn/kỳ, kết quả tạo theo tòa và dữ liệu thiếu. Hiện đủ giá đã lưu, số lượng, giảm trừ, tổng, đã trả, còn nợ. Nháp chưa được thanh toán.
- [ ] **M4 · Thanh toán** — Hoàn thiện thanh toán một phần/toàn bộ, tải chứng từ, lịch sử, duyệt/từ chối và Checkout Stripe. Chỉ Manager có quyền duyệt theo API. Khóa nút khi gửi, xử lý khoản chờ chiếm hạn mức và lỗi 409. Sau thay đổi, làm mới hóa đơn, lịch sử, công nợ, dashboard và báo cáo.
- [ ] **M4 · Trang trả về Stripe** — Rà soát `/payments/success`, `/payments/cancel`. Chỉ đọc trạng thái từ backend, chờ có giới hạn, cho kiểm tra lại, mất ngữ cảnh dẫn về lịch sử. Tải lại trang không tạo giao dịch và không tự xác nhận thanh toán.
- [ ] **M3–M5 · Dashboard, công nợ và báo cáo** — Hoàn thiện cả hai dashboard. Ghép thông báo từ A. Công nợ dùng cùng kiểu hóa đơn, hiển thị đúng phạm vi tổng. Ba báo cáo dùng cùng dữ liệu CSV cho bảng, biểu đồ và tải tệp. Thử ngày sai, CSV rỗng, tiếng Việt và phạm vi tòa.
- [ ] **M6 · Đối soát** — Chạy chuỗi A101 và đối chiếu sau từng giao dịch. Kiểm tra responsive các màn hình tài chính, A review kết quả nghiệp vụ và các trạng thái lỗi.

### Thứ tự phối hợp

| Mốc | Người A | Người B | Điểm ghép và kết quả |
| --- | --- | --- | --- |
| M0 | Rà nền tảng và thành phần chung | Thiết kế kiểu tài chính, dữ liệu mẫu và báo cáo | Cùng chạy được bản hiện tại, chốt các file dùng chung |
| M1 | Tài khoản, phiên đăng nhập và quyền | Chuẩn bị kiểu hóa đơn/dashboard, review đăng nhập | Đăng nhập thật theo ba vai trò |
| M2 | Tòa, căn, cư dân và mã mời | Phí, giá và chỉ số | A bàn giao ID tòa/căn và diện tích để B tạo dữ liệu tính phí |
| M3 | Thông báo, sửa chữa và nhật ký | Hóa đơn, dashboard và công nợ | Có hóa đơn phát hành để thử thanh toán |
| M4 | Thử quyền truy cập và review luồng cư dân | Chứng từ, duyệt tiền và Stripe | Đối soát khoản chờ, thành công, từ chối và hủy |
| M5 | Hoàn thiện hỗ trợ, nối thông báo dashboard | Báo cáo, CSV và làm mới dữ liệu liên quan | Ghép toàn bộ luồng và xử lý lỗi tích hợp |
| M6 | Review phần B, sửa giao diện chung | Review phần A, sửa tài chính | Cùng nghiệm thu mục 5 và ghi rõ phần bị chặn |

### Quy ước khi sửa file chung

- Người A giữ đầu mối `app/App.tsx`, `app/session.ts`, `services/api.ts`, `types/index.ts`, các component và CSS dùng chung. Khi B cần route, kiểu hoặc sửa client, trao đổi trước rồi thống nhất ai sửa trong PR đó.
- Hai người có thể bổ sung kiểu cục bộ trong module của mình. Chỉ đưa kiểu dùng chung vào `types/index.ts` khi đã thống nhất.
- Mỗi người sửa dữ liệu demo và kiểm thử gắn với nghiệp vụ của mình. Nếu cùng cần sửa một file, ghép PR thứ nhất trước rồi người còn lại cập nhật nhánh.
- Mỗi PR có một người thực hiện và người còn lại review. Ưu tiên ghép thay đổi nền tảng trước thay đổi phụ thuộc.
- Danh sách URL là phạm vi cần rà soát. Đối chiếu router thực tế trước khi thêm trang mới, vì bản hiện tại có chức năng nằm trong modal hoặc trang chi tiết.

## 4. Các điểm cần phối hợp với backend

| Mã và người theo dõi | Phát hiện từ mã nguồn | Hướng xử lý |
| --- | --- | --- |
| B1 · Người A · trước khi kết thúc cư trú | [Endpoint](../backend/src/main/java/com/ducvm/backend/controller/ResidentController.java#L116) cần `linkId` nhưng [ApartmentLink](../backend/src/main/java/com/ducvm/backend/dto/response/ResidentResponses.java#L34) thiếu ID liên kết | Bổ sung `linkId` vào DTO và mapper. Trong lúc chờ, cho xem lịch sử và tạo liên kết. Không dùng ID căn hộ hoặc cư dân thay thế |
| B2 · Người B · khi đổi giá | [Dịch vụ phí](../backend/src/main/java/com/ducvm/backend/service/impl/FeeManagementServiceImpl.java) từ chối khoảng giá chồng nhau. Chưa có API đóng giá vô thời hạn | Dùng khoảng có ngày kết thúc trong demo. Đề nghị hỗ trợ đóng giá cũ khi thêm giá mới. Kiểm thử giá cũ vẫn giữ trên hóa đơn đã lập |
| B3 · Người B · trước khi nghiệm thu UC-07 | [Tìm công nợ](../backend/src/main/java/com/ducvm/backend/dto/request/DebtRequests.java) chưa có kỳ. [Báo cáo nợ](../backend/src/main/java/com/ducvm/backend/service/impl/ReportServiceImpl.java#L67) lấy nợ hiện còn với hạn trả đến ngày chọn | Bổ sung cùng bộ lọc kỳ cho danh sách và tổng. Tạm ghi rõ phạm vi hiện tại. Không tính tổng toàn bộ bằng một trang hoặc diễn giải CSV là số dư lịch sử |
| B4 · Người B · trước demo thanh toán | [Số dư hiển thị](../backend/src/main/java/com/ducvm/backend/service/impl/InvoiceServiceImpl.java) chỉ trừ khoản thành công. [Giới hạn tạo giao dịch](../backend/src/main/java/com/ducvm/backend/service/impl/PaymentServiceImpl.java#L40) còn trừ các khoản đang chờ | Đề nghị trả thêm số có thể thanh toán. Hiện xử lý 409 bằng cách tải lại hóa đơn và mở lịch sử. Rời Checkout qua trang hủy có thể vẫn còn khoản chờ |
| B5 · A và B | Lịch sử và chi tiết giao dịch theo liên kết đang hoạt động | Đã sửa truy vấn danh sách và đếm. FinancePostgresTests kiểm tra sau khi kết thúc liên kết. |
| B6 · Người A · chức năng mở rộng của màn hình | Chưa có danh sách người cùng căn cho Resident, API gửi thẳng theo tòa, thống kê đã đọc của người nhận hoặc danh sách nhân sự cho Manager | Chỉ hiện dữ liệu được cấp. Gửi cho danh sách người nhận đã chọn. Cho Manager tự nhận sửa chữa trước. Bổ sung API đúng phạm vi để hoàn thiện các thao tác nhóm |
| B7 · Người B phối hợp Người A · khi phát hành | Truy vấn hóa đơn có thể trả nháp cho Resident. Dịch vụ phát hành và thanh toán chưa tự gửi thông báo theo UC-04/06 | Gắn nhãn nháp, khóa thanh toán và thống nhất việc ẩn nháp ở backend. Dùng chức năng gửi thủ công đến khi backend phát thông báo từ sự kiện nghiệp vụ |

**Ngoài MVP theo README** gồm xuất PDF, gửi email/SMS và phân tích nhật ký. Nhập hàng loạt chỉ số cần thống nhất riêng. Các điểm B1–B7 là phần cần theo dõi khi tích hợp.

## 5. Kịch bản nghiệm thu

Chuẩn bị một Admin, hai Manager ở hai tòa, hai cư dân ở hai căn khác nhau và một mã mời đã dùng. Chọn một kỳ chưa có hóa đơn. Với căn A101 diện tích 60 m², đặt phí quản lý 5.000 đ/m², phí cố định 50.000 đ, điện từ 100 đến 150 kWh với giá 3.000 đ/kWh. Giả sử chỉ ba loại phí này đang áp dụng, không giảm trừ. Tổng phải là **500.000 đ**.

| Bước thử trên A101 | Đã trả | Còn nợ | Có thể gửi thanh toán mới tối đa |
| --- | ---: | ---: | ---: |
| Vừa phát hành | 0 đ | 500.000 đ | 500.000 đ |
| Đã gửi chứng từ 200.000 đ, chờ duyệt | 0 đ | 500.000 đ | 300.000 đ |
| Manager duyệt 200.000 đ | 200.000 đ | 300.000 đ | 300.000 đ |
| Đã tạo phiên Stripe 300.000 đ, chờ xác nhận | 200.000 đ | 300.000 đ | 0 đ |
| Backend xác nhận Stripe thành công | 500.000 đ | 0 đ | 0 đ |

Cột cuối dùng để kiểm thử giới hạn của backend. API hóa đơn hiện chưa trả trực tiếp giá trị này. Nếu Manager từ chối ở bước chờ duyệt, số còn nợ vẫn là 500.000 đ và hạn mức trở lại 500.000 đ.

### 13 ca theo mục 14 của README

- [ ] **01 · Người A** Admin tạo Manager. Manager không vào được trang quản trị tài khoản và không thể tự nâng quyền.
- [ ] **02 · Người A** Đăng ký bằng mã hợp lệ, thử mã đã dùng và hết hạn. Form công khai không cho chọn vai trò.
- [ ] **03 · Người A + Người B** Resident A mở trực tiếp URL căn hộ và hóa đơn B. Kiểm tra cả phản hồi API và dữ liệu còn trong bộ nhớ khi đổi tài khoản.
- [ ] **04 · Người A + Người B** Tạo tòa, căn, cư dân, phí và chỉ số. Thử trùng căn, trùng chỉ số, chỉ số giảm và giá chồng thời gian.
- [ ] **05 · Người B** Tạo nháp, thử tạo lại cùng căn/kỳ, tạo theo tòa có căn đã lập và thử kỳ thiếu chỉ số.
- [ ] **06 · Người B** Đổi giá kỳ sau. Mở lại hóa đơn cũ, đối chiếu đơn giá, số lượng và từng thành tiền.
- [ ] **07 · Người B** Stripe thử nghiệm thành công. Xác nhận với backend rằng webhook hợp lệ cập nhật giao dịch và hóa đơn đúng một lần.
- [ ] **08 · Người B** Thử thiếu chứng từ, tệp sai loại, chứng từ dùng lại, duyệt đúng tòa và duyệt ngoài quyền. Chờ duyệt chưa giảm nợ.
- [ ] **09 · Người B** Tải lại trang kết quả, thử webhook lặp ở backend, gửi khoản vượt hạn mức và thử hai lần nhấn liên tiếp.
- [ ] **10 · Người B** Thử thất bại, rời Checkout và bị từ chối thủ công. Không hiển thị đã trả khi backend chưa xác nhận.
- [ ] **11 · Người B** Đối chiếu hóa đơn, công nợ và dashboard sau từng bước A101. Đối chiếu CSV nợ với các hóa đơn còn nợ đã đến hạn theo ngày chọn.
- [ ] **12 · Người B** Thử cả ba báo cáo, phạm vi tòa, khoảng ngày, bảng trống, dấu tiếng Việt và tệp CSV tải xuống.
- [ ] **13 · Người A** Cư dân gửi yêu cầu, Manager cập nhật, cư dân thấy kết quả. Tài khoản khác không xem được yêu cầu đó.

**Điều kiện bàn giao từng phần.** Có trạng thái đang tải, trống, thành công, lỗi và cách thử lại phù hợp. Mỗi chức năng có test luồng đúng và ít nhất một lỗi. Kiểm tra thêm đổi mật khẩu, nhiều yêu cầu cùng hết phiên, thông báo đã đọc và phạm vi nhật ký. Chạy lint, kiểm tra kiểu, test và build. Ghi cách thử, ảnh giao diện và phần còn phụ thuộc backend trong PR. Người phụ trách chạy kiểm thử và người còn lại review. Người A ghi kết quả ca 01–03 và 13, Người B ghi kết quả ca 04–12. Mỗi ca ghi đạt, chưa đạt hoặc bị chặn kèm bằng chứng và người xử lý tiếp. Theo quy ước repo, dùng nhánh `feature/*`, review theo cặp và đưa PR vào `develop` khi nhóm có nhánh này.

### Kết quả kiểm tra tích hợp phần B

Bảng dưới ghi nhận đợt kiểm thử trước khi cấu hình Stripe. Sau đó nhóm đã kiểm thử thành công Checkout và webhook tự động trên sandbox. Xem [nhật ký phát triển](DEVELOPMENT_LOG.md) để biết các ca còn mở.

Đã chạy Chrome với Vite, Spring Boot và PostgreSQL 19 riêng, khởi tạo từ schema.sql. JDBC dùng cấu hình truy vấn mặc định. Kiểm thử hồi quy ở backend/src/test/java/com/ducvm/backend/FinancePostgresTests.java dùng transaction được rollback, chỉ giả lập StripeGateway. Chạy Gradle test với database thử đã có schema và cấu hình JWT như khi chạy backend.

| Ca | Kết quả | Bằng chứng |
| --- | --- | --- |
| 04 | Đạt phần B | Tạo ba phí, giá chồng trả 409, chỉ số giảm trả 400, ghi trùng trả 409. |
| 05 | Đạt | Thiếu chỉ số và lập trùng trả 409. Lập theo tòa bỏ qua A101 đã lập, tạo được B101. Khóa sửa chỉ số sau khi lập. |
| 06 | Đạt | Điện tháng 12 giá 3.000 đ, tháng 1 giá 4.000 đ. A101 vẫn 500.000 đ, B101 kỳ mới 550.000 đ. |
| 07 | Chặn tích hợp Stripe | Chưa cấu hình khóa Stripe, Checkout trả 503. Mô phỏng sự kiện thành công qua StripeGateway, chưa thử chữ ký và dịch vụ Stripe thật. |
| 08 | Đạt các luồng chính | Tải và xem PNG, dùng lại trả 409, quản lý khác tòa duyệt trả 403. Duyệt đúng tòa trả 200. |
| 09 | Một phần | Vượt hạn mức trả 409. Gửi cùng sự kiện mô phỏng hai lần chỉ lưu một bản ghi. Cần thử nhấn lặp và tải lại với Stripe test. |
| 10 | Một phần | Từ chối thiếu lý do trả 400, có lý do trả 200 và không giảm nợ. Chưa thử hủy tại Stripe. |
| 11 | Một phần | Chờ duyệt vẫn nợ 500.000 đ, duyệt 200.000 đ còn 300.000 đ. Hai dashboard và tổng công nợ khớp. Tất toán bằng sự kiện mô phỏng trên hóa đơn thử độc lập. |
| 12 | Đạt các luồng chính | Đối chiếu ba CSV từ API. Nợ A101 hiện khi chọn hạn 04/01/2027. Manager thiếu tòa trả 400, khác tòa trả 403, Admin được xem tổng hợp. |

Kế hoạch tại thời điểm lập bảng là người B và người phụ trách backend tiếp tục ca 07, 09–11 với Stripe test. Người A review kết quả.
