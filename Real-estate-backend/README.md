# Real-estate-backend

REST API cho sàn giao dịch bất động sản. Frontend nằm ở project **Real-estate-frontend**.

- Slide trình bày: https://canva.link/kv60ijnvbpm993b

## Công nghệ

Java 17, Spring Boot 3.5 (Web, Data JPA, Security, Validation), JWT, Swagger (springdoc), MySQL hoặc MariaDB.

## Cách chạy

Cần có: JDK 17 trở lên, Maven, MySQL (XAMPP cũng được).

1. **Tạo database.** Mở phpMyAdmin, tạo database tên `home_24h`, bảng mã `utf8mb4_unicode_ci`.
2. **Import theo đúng thứ tự:**
   1. `database/01_home_24h.sql`: dữ liệu gốc của đề bài, giữ nguyên.
   2. `database/02_upgrade.sql`: thêm bảng `orders`, cột mới và chuẩn hoá giá. Chỉ chạy **một lần**.
      Database đã nâng cấp từ trước thì chạy thêm: ``ALTER TABLE `realestate` MODIFY `price_rent` bigint(20) DEFAULT NULL COMMENT 'giá cho thuê';``
3. **Chạy:**

   ```bash
   mvn spring-boot:run
   ```

4. Mở Swagger: <http://localhost:8080/swagger-ui.html>

Mặc định kết nối bằng tài khoản `root`, không mật khẩu như XAMPP. Nếu khác, đặt biến môi trường:

| Biến | Ý nghĩa | Mặc định |
|---|---|---|
| `DB_URL` | Đường dẫn JDBC | `jdbc:mysql://localhost:3306/home_24h...` |
| `DB_USER`, `DB_PASSWORD` | Tài khoản MySQL | `root`, trống |
| `JWT_SECRET` | Khoá ký token, ít nhất 32 ký tự | Sinh ngẫu nhiên mỗi lần chạy |
| `CORS_ORIGINS` | Địa chỉ frontend được phép gọi | localhost, mọi cổng |
| `UPLOAD_DIR` | Thư mục lưu ảnh | `uploads` |
| `GEMINI_API_KEY` (hoặc `AI_API_KEY`) | Khoá Gemini API cho tính năng tìm kiếm tự nhiên & trợ lý đăng tin | Trống (tự fallback sang bộ phân tích tiếng Việt) |
| `AI_MODEL` | Model Gemini sử dụng | `gemini-2.5-flash` |
| `AI_TIMEOUT_SECONDS` | Thời gian chờ tối đa khi gọi Gemini API | `15` |
| `AI_RATE_LIMIT_PER_MINUTE` | Giới hạn số yêu cầu AI mỗi phút trên mỗi IP / tài khoản | `20` |

## Tài khoản thử

| Tài khoản | Mật khẩu | Quyền |
|---|---|---|
| `robert` | `1234` | Quản trị viên (ADMIN) |
| `janet` | `1234` | HomeSeller (STAFF), chỉ xoá được tin BĐS do mình tạo |

Khách hàng tự đăng ký trên trang web. Đây là mật khẩu của bộ dữ liệu mẫu, phải đổi nếu triển khai thật.

## Cấu trúc thư mục

```
src/main/java/com/devcamp/realestate
├── controller   Nhận yêu cầu HTTP. CrudController là lớp cha của 18 controller quản trị
├── service      Nghiệp vụ. CrudService dùng chung; ListingService, OrderService, AuthService có luật riêng
├── repository   Truy vấn database bằng Spring Data JPA
├── entity       18 bảng dữ liệu
├── dto          Dữ liệu vào và ra của API công khai
├── security     Tạo và đọc token JWT
├── config       Phân quyền, CORS, Swagger, mã hoá mật khẩu cũ
└── exception    Đổi lỗi thành JSON thống nhất
```

Luồng xử lý: client → JwtAuthFilter → Controller → Service → Repository → MySQL.

## API chính

| API | Mô tả | Ai gọi được |
|---|---|---|
| `GET /api/public/realestates` | Danh mục: lọc, sắp xếp, phân trang | Mọi người |
| `GET /api/public/realestates/{id}` | Chi tiết tin | Mọi người |
| `POST /api/public/orders` | Đặt lịch xem, đặt mua, đặt thuê | Mọi người |
| `POST /api/auth/customer/register`, `/login` | Khách đăng ký, đăng nhập | Mọi người |
| `POST /api/auth/login` | Nhân viên đăng nhập | Mọi người |
| `/api/account/**` | Tin và đơn của tôi | Khách đã đăng nhập |
| `/api/{bảng}` (GET, POST, PUT) | Quản lý từng bảng | Nhân viên |
| `POST /api/public/ai/chat` | Trò chuyện với trợ lý AI: trả tin thật phù hợp và đánh giá tin đang xem | Mọi người |
| `POST /api/public/ai/search` | Chuyển câu tiếng Việt tự nhiên thành bộ lọc danh mục | Mọi người |
| `POST /api/ai/listing/parse` | Bóc tách đoạn tin rao thành dữ liệu biểu mẫu đăng tin | Đã đăng nhập |
| `POST /api/ai/listing/draft` | Gợi ý tiêu đề, mô tả và cảnh báo mâu thuẫn / giá lệch mặt bằng | Đã đăng nhập |
| `DELETE /api/{bảng}/{id}` | Xoá | Quản trị viên hoặc STAFF với tin BĐS do mình tạo |
| `/api/employees`, `/api/subscriptions` | Nhân viên, đăng ký thông báo | Quản trị viên |

Phân trang: `page` bắt đầu từ 0, `size` là số dòng. Tương ứng trong SQL: `LIMIT size OFFSET page * size`.

## Thay đổi so với dữ liệu gốc

- `price` nhỏ hơn 1000 được hiểu là **tỷ đồng**, `price_rent` nhỏ hơn 100 là **triệu đồng**. Tất cả đổi về đồng.
- `price_rent` từ 700 đến 2500 được hiểu là **USD**, tạm quy đổi 1 USD = 25.000 đ. Đây là suy luận từ dữ liệu; muốn đổi tỷ giá thì sửa mục 4 của `02_upgrade.sql` trước khi import.
- Tin chỉ có giá thuê chuyển từ "cần bán" sang "cho thuê".
- Mật khẩu nhân viên được mã hoá BCrypt ở lần chạy đầu tiên.

## Kiểm thử

```bash
mvn test
```

Test dùng database H2 trong bộ nhớ, không đụng tới MySQL.
