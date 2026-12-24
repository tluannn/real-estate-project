# Real-estate-frontend

Trang khách hàng và trang quản trị của sàn giao dịch bất động sản. Backend nằm ở project **Real-estate-backend**.

- Slide trình bày: https://canva.link/kv60ijnvbpm993b

## Công nghệ

HTML, CSS, JavaScript, jQuery 3, Bootstrap 4, AdminLTE 3, DataTables, Select2, Chart.js, Font Awesome 5. Thư viện nằm sẵn trong `vendor`, không cần cài thêm.

## Cách chạy

1. Chạy backend trước, tại `http://localhost:8080`.
2. Mở thư mục này bằng VS Code, bấm chuột phải vào `index.html` rồi chọn **Open with Live Server**. Hoặc chạy:

   ```bash
   python -m http.server 5500
   ```

3. Trang khách hàng: <http://localhost:5500/index.html>
4. Trang quản trị: <http://localhost:5500/admin/login.html>, tài khoản `robert`, mật khẩu `1234`.

Không mở file bằng cách bấm đúp, vì trình duyệt sẽ chặn gọi API. Backend ở địa chỉ khác thì sửa `js/config.js`.

## Các trang

| File | Chức năng |
|---|---|
| `index.html` | Trang chủ: tìm nhanh, tin mới, dự án có nhiều tin |
| `listings.html` | Danh mục: 10 điều kiện lọc, sắp xếp, phân trang |
| `detail.html` | Chi tiết tin, tin tương tự, form đặt hàng |
| `login.html` | Đăng nhập, đăng ký |
| `post.html` | Đăng tin, sửa tin, tải ảnh |
| `account.html` | Đơn đã đặt và tin đã đăng |
| `admin/index.html` | Dashboard |
| `admin/entity.html?r=...` | Quản lý một bảng bất kỳ trong 18 bảng |

## Cách tổ chức code

- `js/common.js`: gọi API, định dạng tiền và ngày, chống XSS (`esc`), hiện lỗi form. Dùng chung cho cả hai trang.
- `js/site.js`: header, footer, thẻ tin, hình minh hoạ cho tin chưa có ảnh.
- `admin/js/entities.js`: khai báo cột, ô nhập và bộ lọc của 18 bảng.
- `admin/js/entity.js`: đọc khai báo ở trên để vẽ bảng và form. Thêm bảng mới chỉ cần thêm một mục trong `entities.js`.

## Luồng xử lý chính

- **Đặt hàng:** khách mở tin, gửi form, backend kiểm tra và lưu đơn trạng thái "Mới", nhân viên bấm "Đã liên hệ" rồi "Hoàn thành".
- **Đăng tin:** khách gửi tin ở trạng thái "Chờ duyệt", nhân viên bấm "Duyệt", tin hiện trên trang.
