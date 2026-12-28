-- =====================================================================
-- 02_upgrade.sql: nâng cấp database home_24h cho dự án sàn bất động sản
-- Chạy ĐÚNG MỘT LẦN, sau khi đã import 01_home_24h.sql.
-- Không xoá bảng hay dòng dữ liệu nào của bản gốc.
-- =====================================================================
SET NAMES utf8mb4;

-- 1. address_map: bản gốc chưa có khoá chính
ALTER TABLE `address_map`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT,
  ADD PRIMARY KEY (`id`);

-- 2. customers: thêm tài khoản đăng nhập cho khách; email gốc chỉ dài 24 ký tự
ALTER TABLE `customers`
  MODIFY `email` varchar(150) DEFAULT NULL,
  ADD COLUMN `password` varchar(255) DEFAULT NULL COMMENT 'Mật khẩu đã mã hoá BCrypt; NULL = chưa có tài khoản';

-- 3. realestate: trạng thái duyệt tin, chỉ mục cho màn hình tìm kiếm; price_rent gốc là int, tràn ở 2,14 tỷ
ALTER TABLE `realestate`
  MODIFY `price_rent` bigint(20) DEFAULT NULL COMMENT 'giá cho thuê',
  ADD COLUMN `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '0.Chờ duyệt 1.Đang hiển thị 2.Từ chối 3.Đã giao dịch 4.Đã ẩn',
  ADD KEY `idx_re_search` (`status`, `request`, `type`),
  ADD KEY `idx_re_district` (`district_id`),
  ADD KEY `idx_re_project` (`project_id`),
  ADD KEY `idx_re_customer` (`customer_id`),
  ADD KEY `idx_re_price` (`price`),
  ADD KEY `idx_re_price_rent` (`price_rent`);

-- 4. Đưa giá về cùng đơn vị VNĐ.
--    Bản gốc ghi lẫn lộn: price = 3 nghĩa là 3 tỷ; price_rent = 15 nghĩa là 15 triệu/tháng;
--    price_rent từ 700 đến 2500 được hiểu là USD/tháng, tạm quy đổi 1 USD = 25.000 đ.
UPDATE `realestate` SET `price` = `price` * 1000000000 WHERE `price` > 0 AND `price` < 1000;
UPDATE `realestate` SET `price_rent` = CASE
    WHEN `price_rent` < 100 THEN `price_rent` * 1000000
    ELSE `price_rent` * 25000 END
  WHERE `price_rent` > 0 AND `price_rent` < 10000;

-- 5. Bản gốc ghi mọi tin là "cần bán" (0), kể cả tin chỉ có giá thuê.
UPDATE `realestate` SET `request` = 3
  WHERE `request` = 0 AND COALESCE(`price`, 0) = 0 AND `price_rent` > 0;

-- Mã 1 không có trong danh mục nhu cầu; tin mang mã này có giá thuê nên chuyển sang "cho thuê".
UPDATE `realestate` SET `request` = 3 WHERE `request` = 1 AND `price_rent` > 0;

-- Tên tiện ích bị lưu dưới dạng mã HTML (GYM &amp; SPA)
UPDATE `utilities` SET `name` = REPLACE(`name`, '&amp;', '&');

-- 6. Bảng đơn đặt lịch xem / đặt mua / đặt thuê
CREATE TABLE `orders` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `realestate_id` int(11) NOT NULL COMMENT 'Tin được đặt',
  `customer_id` int(11) DEFAULT NULL COMMENT 'NULL nếu khách chưa đăng nhập',
  `full_name` varchar(255) NOT NULL,
  `phone` varchar(20) NOT NULL,
  `email` varchar(150) DEFAULT NULL,
  `order_type` tinyint(4) NOT NULL DEFAULT 0 COMMENT '0.Xem nhà 1.Đặt mua 2.Đặt thuê',
  `visit_date` date DEFAULT NULL COMMENT 'Ngày hẹn xem',
  `message` varchar(1000) DEFAULT NULL,
  `status` tinyint(4) NOT NULL DEFAULT 0 COMMENT '0.Mới 1.Đã liên hệ 2.Hoàn thành 3.Đã huỷ',
  `note` varchar(1000) DEFAULT NULL COMMENT 'Ghi chú của nhân viên',
  `handled_by` int(11) DEFAULT NULL COMMENT 'Nhân viên xử lý',
  `create_date` datetime NOT NULL DEFAULT current_timestamp(),
  `update_date` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_orders_status` (`status`),
  KEY `idx_orders_customer` (`customer_id`),
  CONSTRAINT `fk_orders_realestate` FOREIGN KEY (`realestate_id`) REFERENCES `realestate` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Đơn đặt hàng của khách';
