-- ============================================================
-- TroSmart - Seed Data
-- Mật khẩu tất cả tài khoản: TroSmart@2026
-- BCrypt hash của "TroSmart@2026" (strength=10)
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;
SET NAMES utf8mb4;

-- ─────────────────────────────────────────────────────────────
-- 0. LÀM SẠCH DATABASE (Tránh lỗi Duplicate ID)
-- ─────────────────────────────────────────────────────────────
TRUNCATE TABLE `Notification`;
TRUNCATE TABLE `Message`;
TRUNCATE TABLE `Conversation`;
TRUNCATE TABLE `Monthly_Bill`;
TRUNCATE TABLE `Record`;
TRUNCATE TABLE `Contracts`;
TRUNCATE TABLE `Post_Rule`;
TRUNCATE TABLE `Post_Image`;
TRUNCATE TABLE `Post`;
TRUNCATE TABLE `ROOM_AMENITY`;
TRUNCATE TABLE `Amenity`;
TRUNCATE TABLE `Room`;
TRUNCATE TABLE `Properties`;
TRUNCATE TABLE `User`;
TRUNCATE TABLE `Role`;

-- ─────────────────────────────────────────────────────────────
-- 1. ROLE
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Role` (`role_id`, `name`, `description`) VALUES
    (1, 'admin',  'System administrator'),
    (2, 'owner',  'Property owner / landlord'),
    (3, 'tenant', 'Room tenant');

-- ─────────────────────────────────────────────────────────────
-- 2. USER
--    user_id 1  : admin
--    user_id 2  : Nguyễn Văn An   (owner  - có 2 khu trọ)
--    user_id 3  : Trần Thị Bình   (owner  - có 1 khu trọ)
--    user_id 4  : Lê Minh Khoa    (tenant - đang thuê, bill paid)
--    user_id 5  : Phạm Thị Lan    (tenant - đang thuê, bill pending_confirm)
--    user_id 6  : Hoàng Văn Đức   (tenant - hợp đồng pending, chưa ký)
--    user_id 7  : Vũ Thị Mai      (tenant - không có hợp đồng, đang tìm phòng)
-- ─────────────────────────────────────────────────────────────

INSERT INTO `User`
    (`user_id`, `email`, `password_hash`, `full_name`, `phone`, `role_id`,
     `avatar_url`, `cccd_number`, `qr_code_url`, `created_at`)
VALUES
(1,
 'admin@trosmart.vn',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m', -- TroSmart@2026
 'TroSmart Admin', '0900000000', 1,
 NULL, NULL, NULL,
 '2026-01-01 00:00:00'),

(2,
 'an.owner@gmail.com',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Nguyễn Văn An', '0912345678', 2,
 '/uploads/avatars/owner_an.jpg',
 '001085012345',
 '/uploads/qr/owner_an_qr.png',
 '2026-01-05 08:00:00'),

(3,
 'binh.owner@gmail.com',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Trần Thị Bình', '0923456789', 2,
 '/uploads/avatars/owner_binh.jpg',
 '001085023456',
 '/uploads/qr/owner_binh_qr.png',
 '2026-01-10 09:00:00'),

(4,
 'khoa.tenant@gmail.com', -- ĐÃ FIX: Thêm email thực tế thay vì để trống
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Lê Minh Khoa', '0934567890', 3,
 '/uploads/avatars/tenant_khoa.jpg',
 '001085034567',
 NULL,
 '2026-01-15 10:00:00'),

(5,
 'lan.tenant@gmail.com',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Phạm Thị Lan', '0945678901', 3,
 '/uploads/avatars/tenant_lan.jpg',
 '001085045678',
 NULL,
 '2026-02-01 11:00:00'),

(6,
 'duc.tenant@gmail.com',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Hoàng Văn Đức', '0956789012', 3,
 NULL,
 '001085056789',
 NULL,
 '2026-03-01 12:00:00'),

(7,
 'mai.tenant@gmail.com',
 '$2a$10$333njc8N8m1B08gY/CvnZODaJMAvitu.VmQZ0F2NYVkeUb5Q5V58m',
 'Vũ Thị Mai', '0967890123', 3,
 NULL, NULL, NULL,
 '2026-04-01 13:00:00');

-- ─────────────────────────────────────────────────────────────
-- 3. PROPERTIES
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Properties`
    (`property_id`, `owner_id`, `name`, `street`, `ward`, `district`, `city`,
     `latitude`, `longitude`, `type`, `is_active`, `created_at`)
VALUES
(1, 2,
 'Nhà Trọ Văn An 1',
 '15 Ngõ 68 Trung Liệt', 'Trung Liệt', 'Đống Đa', 'Hà Nội',
 21.0245000, 105.8412000,
 'house', TRUE,
 '2026-01-06 08:00:00'),

(2, 2,
 'Nhà Trọ Văn An 2',
 '42 Phố Dịch Vọng Hậu', 'Dịch Vọng Hậu', 'Cầu Giấy', 'Hà Nội',
 21.0378000, 105.7921000,
 'mini_apartment', TRUE,
 '2026-01-06 09:00:00'),

(3, 3,
 'Mini Apartment Trần Bình',
 '88 Phố Bạch Mai', 'Bạch Mai', 'Hai Bà Trưng', 'Hà Nội',
 21.0151000, 105.8534000,
 'apartment', TRUE,
 '2026-01-11 09:00:00');

-- ─────────────────────────────────────────────────────────────
-- 4. ROOM
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Room`
    (`room_id`, `property_id`, `room_number`, `area_sqm`, `max_capacity`,
     `base_price`, `elec_price_kwh`, `water_price_m3`, `elec_kind`, `status`, `created_at`)
VALUES
-- property 1
(1, 1, '101', 18.50, 2, 2500000, 3500, 15000, 'elec_normal',   'available',   '2026-01-06 10:00:00'),
(2, 1, '102', 20.00, 2, 2800000, 3500, 15000, 'elec_normal',   'unavailable', '2026-01-06 10:00:00'),
(3, 1, '103', 22.00, 3, 3000000, 3500, 15000, 'elec_normal',   'unavailable', '2026-01-06 10:00:00'),
(4, 1, '104', 25.00, 2, 3200000, 3500, 15000, 'elec_service',  'available',   '2026-01-06 10:00:00'),
-- property 2
(5, 2, '201', 30.00, 2, 4500000, 4000, 20000, 'elec_service',  'available',   '2026-01-06 11:00:00'),
(6, 2, '202', 35.00, 3, 5000000, 4000, 20000, 'elec_service',  'available',   '2026-01-06 11:00:00'),
-- property 3
(7, 3, 'A01', 28.00, 2, 4000000, 3800, 18000, 'elec_normal',   'available',   '2026-01-11 10:00:00'),
(8, 3, 'A02', 32.00, 2, 4800000, 3800, 18000, 'elec_service',  'available',   '2026-01-11 10:00:00'),
(9, 3, 'A03', 40.00, 4, 6000000, 3800, 18000, 'elec_service',  'available',   '2026-01-11 10:00:00');

-- ─────────────────────────────────────────────────────────────
-- 5. AMENITY
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Amenity` (`amenity_id`, `name`, `icon`) VALUES
(1,  'Điều hòa',            'ac_unit'),
(2,  'Máy nước nóng',       'hot_tub'),
(3,  'Tủ lạnh',             'kitchen'),
(4,  'Máy giặt',            'local_laundry_service'),
(5,  'Wifi',                'wifi'),
(6,  'Chỗ để xe máy',       'two_wheeler'),
(7,  'Chỗ để ô tô',         'directions_car'),
(8,  'Ban công',            'balcony'),
(9,  'Bảo vệ 24/7',         'security'),
(10, 'Camera an ninh',      'videocam'),
(11, 'Thang máy',           'elevator'),
(12, 'Gác xép',             'stairs');

-- ─────────────────────────────────────────────────────────────
-- 6. ROOM_AMENITY
-- ─────────────────────────────────────────────────────────────
INSERT INTO `ROOM_AMENITY` (`room_id`, `amenity_id`, `monthly_fee`) VALUES
-- room 101 (available)
(1, 1, 0),       
(1, 2, 0),       
(1, 5, 100000),  
(1, 6, 100000),  
-- room 102 (Khoa)
(2, 1, 0),
(2, 2, 0),
(2, 3, 0),
(2, 5, 100000),
(2, 6, 100000),
-- room 103 (Lan)
(3, 1, 0),
(3, 2, 0),
(3, 4, 150000),
(3, 5, 100000),
(3, 6, 100000),
-- room 104 (available)
(4, 1, 0),
(4, 2, 0),
(4, 3, 0),
(4, 4, 150000),
(4, 5, 100000),
(4, 6, 100000),
(4, 8, 0),       
-- room 201 (available)
(5, 1, 0),
(5, 2, 0),
(5, 3, 0),
(5, 4, 150000),
(5, 5, 0),       
(5, 6, 100000),
(5, 9, 0),       
(5, 11, 0),      
-- room 202
(6, 1, 0),
(6, 2, 0),
(6, 3, 0),
(6, 4, 150000),
(6, 5, 0),
(6, 7, 300000),  
(6, 9, 0),
(6, 11, 0),
-- room A01 (Đức - pending)
(7, 1, 0),
(7, 2, 0),
(7, 5, 100000),
(7, 6, 100000),
-- room A02
(8, 1, 0),
(8, 2, 0),
(8, 3, 0),
(8, 5, 0),
(8, 6, 100000),
(8, 9, 0),
-- room A03
(9, 1, 0),
(9, 2, 0),
(9, 4, 150000),
(9, 5, 0),
(9, 6, 100000),
(9, 9, 0),
(9, 11, 0);

-- ─────────────────────────────────────────────────────────────
-- 7. POST
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Post`
    (`post_id`, `room_id`, `title`, `description`, `status`, `published_at`, `expires_at`, `created_at`)
VALUES
(1, 1,
 'Phòng trọ 18m² sạch sẽ, thoáng mát - Đống Đa, Hà Nội',
 'Phòng rộng 18m², đầy đủ nội thất cơ bản. Nhà vệ sinh khép kín. Khu vực an ninh, gần chợ Trung Liệt, trường đại học. Chủ nhà thân thiện, hỗ trợ nhiệt tình. Phù hợp cho sinh viên, nhân viên văn phòng.',
 'active', '2026-04-01 08:00:00', '2026-07-01 08:00:00', '2026-04-01 08:00:00'),

(2, 2,
 'Phòng 20m² đầy đủ tiện nghi - Đống Đa, Hà Nội',
 'Phòng rộng rãi, đủ đồ dùng thiết yếu. Gần trung tâm.',
 'hidden', '2026-02-01 08:00:00', NULL, '2026-02-01 08:00:00'),

(3, 3,
 'Phòng 22m² yên tĩnh, an ninh - Đống Đa, Hà Nội',
 'Phòng thoáng, yên tĩnh, thích hợp ở ghép 2-3 người.',
 'hidden', '2026-03-01 08:00:00', NULL, '2026-03-01 08:00:00'),

(4, 4,
 'Phòng 25m² ban công view đẹp - Đống Đa, Hà Nội',
 'Phòng rộng có ban công nhìn ra sân vườn. Điều hòa, máy giặt riêng. Điện theo dịch vụ. Thích hợp cặp đôi hoặc 2 bạn cùng thuê. Gần Đại học Bách Khoa.',
 'active', '2026-04-10 08:00:00', '2026-07-10 08:00:00', '2026-04-10 08:00:00'),

(5, 5,
 'Mini Apartment 30m² full nội thất - Cầu Giấy, Hà Nội',
 'Căn hộ mini cao cấp 30m², đầy đủ nội thất mới. Tòa nhà có thang máy, bảo vệ 24/7. Gần ĐH Quốc Gia, siêu thị Big C. Phù hợp cặp đôi, gia đình nhỏ.',
 'active', '2026-04-15 09:00:00', '2026-07-15 09:00:00', '2026-04-15 09:00:00'),

(6, 7,
 'Phòng apartment 28m² - Hai Bà Trưng, Hà Nội',
 'Phòng thoáng, nội thất đầy đủ. Tòa nhà mới xây.',
 'hidden', '2026-04-20 09:00:00', NULL, '2026-04-20 09:00:00'),

(7, 8,
 'Apartment 32m² cao cấp - Bạch Mai, Hai Bà Trưng',
 'Căn hộ studio 32m², thiết kế hiện đại. Tòa nhà có bảo vệ, camera an ninh toàn bộ. Tiện ích: điều hòa, bếp từ, máy nước nóng, wifi tốc độ cao. Gần bệnh viện Bạch Mai, ĐH Kinh Tế Quốc Dân.',
 'active', '2026-04-20 10:00:00', '2026-07-20 10:00:00', '2026-04-20 10:00:00');

-- ─────────────────────────────────────────────────────────────
-- 8. POST_IMAGE
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Post_Image` (`post_id`, `post_image_url`, `sort_order`) VALUES
(1, '/uploads/posts/p1_img1.jpg', 0),
(1, '/uploads/posts/p1_img2.jpg', 1),
(1, '/uploads/posts/p1_img3.jpg', 2),
(4, '/uploads/posts/p4_img1.jpg', 0),
(4, '/uploads/posts/p4_img2.jpg', 1),
(4, '/uploads/posts/p4_img3.jpg', 2),
(4, '/uploads/posts/p4_img4.jpg', 3),
(5, '/uploads/posts/p5_img1.jpg', 0),
(5, '/uploads/posts/p5_img2.jpg', 1),
(5, '/uploads/posts/p5_img3.jpg', 2),
(7, '/uploads/posts/p7_img1.jpg', 0),
(7, '/uploads/posts/p7_img2.jpg', 1),
(7, '/uploads/posts/p7_img3.jpg', 2),
(7, '/uploads/posts/p7_img4.jpg', 3);

-- ─────────────────────────────────────────────────────────────
-- 9. POST_RULE
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Post_Rule` (`post_id`, `rule_text`, `sort_order`) VALUES
(1, 'Không nuôi thú cưng.',                        0),
(1, 'Không hút thuốc trong phòng.',                1),
(1, 'Đóng cổng trước 23:00.',                      2),
(1, 'Không tụ tập gây ồn ào sau 22:00.',           3),
(4, 'Tối đa 2 người ở.',                           0),
(4, 'Không nuôi thú cưng.',                        1),
(4, 'Không hút thuốc trong phòng.',                2),
(4, 'Khách ở lại qua đêm báo trước chủ nhà.',      3),
(5, 'Tối đa 2 người ở chính thức.',                0),
(5, 'Không hút thuốc, không thú cưng.',            1),
(5, 'Giữ vệ sinh chung khu vực thang bộ.',         2),
(5, 'Không sửa chữa, đóng đinh tự ý.',             3),
(5, 'Đặt cọc 2 tháng tiền nhà.',                   4),
(7, 'Không hút thuốc trong tòa nhà.',              0),
(7, 'Không nuôi thú cưng.',                        1),
(7, 'Phân loại rác đúng nơi quy định.',            2),
(7, 'Không tự ý cho người khác mượn phòng.',       3);

-- ─────────────────────────────────────────────────────────────
-- 10. CONTRACTS
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Contracts`
    (`contract_id`, `room_id`, `tenant_id`, `owner_id`,
     `start_date`, `end_date`, `deposit_amount`,
     `e_signature_otp`, `signed_at`, `status`, `created_at`)
VALUES
(1, 2, 4, 2,
 '2026-02-01', '2027-02-01', 5600000,
 NULL, '2026-02-01 10:30:00', 'active',
 '2026-01-28 08:00:00'),

(2, 3, 5, 2,
 '2026-03-01', '2027-03-01', 6000000,
 NULL, '2026-03-01 09:15:00', 'active',
 '2026-02-25 10:00:00'),

(3, 7, 6, 3,
 '2026-06-01', '2027-06-01', 8000000,
 '482931', NULL, 'pending',
 '2026-05-20 11:00:00'),

(4, 2, 7, 2,
 '2025-06-01', '2026-01-31', 5600000,
 NULL, '2025-06-01 10:00:00', 'expired',
 '2025-05-28 08:00:00');

-- ─────────────────────────────────────────────────────────────
-- 11. RECORD
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Record`
    (`record_id`, `room_id`, `contract_id`,
     `billing_month`, `billing_year`,
     `elec_previous`, `elec_current`, `elec_amount`,
     `water_previous`, `water_current`, `water_amount`,
     `applied_normal_price`)
VALUES
(1, 2, 1,
 3, 2026,
 1250.00, 1382.00, 132.00,   
 45.00,   51.00,   6.00,     
 2800000.00),                

(2, 2, 1,
 4, 2026,
 1382.00, 1510.00, 128.00,   
 51.00,   57.50,   6.50,     
 2800000.00),

(3, 3, 2,
 3, 2026,
 870.00, 1005.00, 135.00,    
 30.00,  37.00,   7.00,      
 3000000.00),

(4, 3, 2,
 4, 2026,
 1005.00, 1148.00, 143.00,   
 37.00,   44.00,   7.00,     
 3000000.00);

-- ─────────────────────────────────────────────────────────────
-- 12. MONTHLY_BILL
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Monthly_Bill`
    (`bill_id`, `record_id`, `billing_date`,
     `room_bill`, `elec_bill`, `water_bill`, `amenity_bill`, `total_amount`,
     `payment_proof_url`, `status`, `paid_at`, `created_at`)
VALUES
(1, 1, '2026-03-05',
 2800000, 462000, 90000, 200000, 3552000,
 '/uploads/proofs/bill1_proof.jpg',
 'paid', '2026-03-12 14:30:00',
 '2026-03-05 08:00:00'),

(2, 2, '2026-04-05',
 2800000, 448000, 97500, 200000, 3545500,
 '/uploads/proofs/bill2_proof.jpg',
 'pending_confirm', NULL,
 '2026-04-05 08:00:00'),

(3, 3, '2026-03-05',
 3000000, 472500, 105000, 350000, 3927500,
 '/uploads/proofs/bill3_proof.jpg',
 'paid', '2026-03-10 16:00:00',
 '2026-03-05 08:00:00'),

(4, 4, '2026-04-05',
 3000000, 500500, 105000, 350000, 3955500,
 NULL,
 'unpaid', NULL,
 '2026-04-05 08:00:00');

-- ─────────────────────────────────────────────────────────────
-- 13. CONVERSATION
-- ─────────────────────────────────────────────────────────────
INSERT INTO `Conversation`
    (`conversation_id`, `user_a`, `user_b`, `post_id`, `last_message_at`, `created_at`)
VALUES
(1, 2, 7, 1,  '2026-05-20 15:45:00', '2026-05-20 15:00:00'),
(2, 3, 6, 6,  '2026-05-21 10:30:00', '2026-05-19 09:00:00'),
(3, 2, 4, NULL,'2026-04-10 11:00:00', '2026-04-10 10:30:00');

-- ─────────────────────────────────────────────────────────────
-- 14. MESSAGE
-- ─────────────────────────────────────────────────────────────
DESCRIBE Message;
INSERT INTO `Message`
    (`conversation_id`, `sender_id`, `content`, `sent_at`, `is_read`, `read_at`)
VALUES
(1, 7, 'Chào anh, em thấy bài đăng phòng 101 của anh. Phòng còn trống không ạ?',
 '2026-05-20 15:00:00', TRUE, '2026-05-20 15:05:00'),
(1, 2, 'Chào em, phòng vẫn còn trống. Em có muốn đến xem trực tiếp không?',
 '2026-05-20 15:10:00', TRUE, '2026-05-20 15:15:00'),
(1, 7, 'Dạ anh cho em hỏi phòng có thể ở 2 người không ạ? Và tiền điện tính theo giá nào ạ?',
 '2026-05-20 15:20:00', TRUE, '2026-05-20 15:25:00'),
(1, 2, 'Được em nhé, phòng tối đa 2 người. Điện tính theo giá nhà nước 3,500đ/kWh. Nước 15,000đ/m³.',
 '2026-05-20 15:30:00', TRUE, '2026-05-20 15:35:00'),
(1, 7, 'Vậy cuối tuần này em đến xem được không anh?',
 '2026-05-20 15:45:00', FALSE, NULL),

(2, 6, 'Chị ơi, em muốn hỏi về phòng A01 ạ. Phòng còn không chị?', '2026-05-19 09:00:00', TRUE, '2026-05-19 09:30:00'),
(2, 3, 'Còn em ơi! Em có thể đến xem phòng bất cứ lúc nào trong giờ hành chính nhé.', '2026-05-19 09:35:00', TRUE, '2026-05-19 10:00:00'),
(2, 6, 'Chị cho em hỏi phòng có thể dọn vào tháng 6 không ạ?', '2026-05-19 10:05:00', TRUE, '2026-05-19 10:15:00'),
(2, 3, 'Được em, chị vừa tạo hợp đồng cho em rồi. Em kiểm tra app và ký xác nhận nhé!', '2026-05-21 10:00:00', TRUE, '2026-05-21 10:05:00'),
(2, 6, 'Dạ em cảm ơn chị nhiều!', '2026-05-21 10:30:00', FALSE, NULL);