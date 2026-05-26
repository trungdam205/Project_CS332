-- TroSmart Seed Data
USE trosmart;

-- Users (password: password123 — BCrypt hash verified)
INSERT INTO users (full_name, email, phone, password, role) VALUES
('Nguyễn Văn Chủ',  'owner@trosmart.vn', '0901234567', '$2b$10$OuEgpmdfMunTAnr5dpzLo.1f0/sFrUj992EsmKg..iiSoMhAD7UDa', 'OWNER'),
('Trần Anh Khoa',    'khoa@gmail.com',     '0912345678', '$2b$10$OuEgpmdfMunTAnr5dpzLo.1f0/sFrUj992EsmKg..iiSoMhAD7UDa', 'TENANT'),
('Lê Thanh Bình',    'binh@gmail.com',     '0923456789', '$2b$10$OuEgpmdfMunTAnr5dpzLo.1f0/sFrUj992EsmKg..iiSoMhAD7UDa', 'TENANT'),
('Phạm Thị Lan',     'lan@gmail.com',      '0934567890', '$2b$10$OuEgpmdfMunTAnr5dpzLo.1f0/sFrUj992EsmKg..iiSoMhAD7UDa', 'TENANT'),
('Hoàng Văn Nam',    'nam@gmail.com',      '0945678901', '$2b$10$OuEgpmdfMunTAnr5dpzLo.1f0/sFrUj992EsmKg..iiSoMhAD7UDa', 'TENANT');


-- Rooms
INSERT INTO rooms (name, floor, area, max_tenants, base_price, electric_price, water_price, description, status, owner_id, tenant_id) VALUES
('P101', 1, 20.5, 2, 2500000, 3500, 15000, 'Phòng tầng 1, thoáng mát, có ban công nhỏ', 'OCCUPIED',  1, 2),
('P102', 1, 18.0, 2, 2300000, 3500, 15000, 'Phòng tầng 1, gần nhà bếp', 'OCCUPIED',  1, 3),
('P201', 2, 22.0, 2, 2800000, 3500, 15000, 'Phòng tầng 2, view tốt', 'OCCUPIED',  1, 4),
('P202', 2, 20.0, 2, 2600000, 3500, 15000, 'Phòng tầng 2, yên tĩnh', 'AVAILABLE', 1, NULL),
('P301', 3, 25.0, 3, 3200000, 3500, 15000, 'Phòng tầng 3, rộng rãi, có gác xép', 'OCCUPIED',  1, 5),
('P302', 3, 20.0, 2, 2700000, 3500, 15000, 'Phòng tầng 3 đang sửa chữa', 'MAINTENANCE', 1, NULL);

-- Bills (tháng 02/2026)
INSERT INTO bills (room_id, billing_month, electric_old, electric_new, electric_price, electric_amount, water_old, water_new, water_price, water_amount, room_price, other_fees, total_amount, paid_amount, status, due_date) VALUES
(1, '2026-02', 1200, 1265, 3500, 227500, 40, 47, 15000, 105000, 2500000, 0, 2832500, 2832500, 'PAID', '2026-02-20'),
(2, '2026-02', 890,  945,  3500, 192500, 30, 37, 15000, 105000, 2300000, 0, 2597500, 2597500, 'PAID', '2026-02-20'),
(3, '2026-02', 560,  610,  3500, 175000, 25, 31, 15000, 90000,  2800000, 0, 3065000, 3065000, 'PAID', '2026-02-20'),
(5, '2026-02', 320,  375,  3500, 192500, 35, 43, 15000, 120000, 3200000, 0, 3512500, 0,       'OVERDUE', '2026-02-20');

-- Bills (tháng 03/2026)
INSERT INTO bills (room_id, billing_month, electric_old, electric_new, electric_price, electric_amount, water_old, water_new, water_price, water_amount, room_price, other_fees, total_amount, paid_amount, status, due_date) VALUES
(1, '2026-03', 1265, 1320, 3500, 192500, 47, 54, 15000, 105000, 2500000, 0, 2797500, 2000000, 'PARTIAL', '2026-03-20'),
(2, '2026-03', 945,  998,  3500, 185500, 37, 44, 15000, 105000, 2300000, 0, 2590500, 0,       'UNPAID',  '2026-03-20'),
(3, '2026-03', 610,  661,  3500, 178500, 31, 37, 15000, 90000,  2800000, 0, 3068500, 0,       'UNPAID',  '2026-03-20'),
(5, '2026-03', 375,  428,  3500, 185500, 43, 51, 15000, 120000, 3200000, 0, 3505500, 0,       'UNPAID',  '2026-03-20');

-- Payments
INSERT INTO payments (bill_id, tenant_id, amount, payment_method, note) VALUES
(1, 2, 2832500, 'BANK_TRANSFER', 'Thanh toán đầy đủ tháng 2'),
(2, 3, 2597500, 'CASH',          'Thanh toán đầy đủ tháng 2'),
(3, 4, 3065000, 'MOMO',          'Thanh toán đầy đủ tháng 2'),
(5, 2, 2000000, 'BANK_TRANSFER', 'Thanh toán một phần tháng 3');

-- Contracts
INSERT INTO contracts (room_id, tenant_id, start_date, end_date, deposit_amount, monthly_rent, terms, is_active) VALUES
(1, 2, '2025-09-01', '2026-08-31', 5000000, 2500000, 'Hợp đồng 1 năm. Thanh toán trước ngày 20 hàng tháng.', TRUE),
(2, 3, '2025-10-01', '2026-09-30', 4600000, 2300000, 'Hợp đồng 1 năm. Thanh toán trước ngày 20 hàng tháng.', TRUE),
(3, 4, '2025-11-01', '2026-10-31', 5600000, 2800000, 'Hợp đồng 1 năm. Thanh toán trước ngày 20 hàng tháng.', TRUE),
(5, 5, '2025-12-01', '2026-11-30', 6400000, 3200000, 'Hợp đồng 1 năm. Thanh toán trước ngày 20 hàng tháng.', TRUE);

-- Repair Requests
INSERT INTO repair_requests (room_id, tenant_id, title, description, priority, status, owner_note) VALUES
(1, 2, 'Quạt trần bị hỏng', 'Quạt không quay được, đã thử đổi cầu chì nhưng vẫn không được', 'MEDIUM', 'DONE',        'Đã thay motor quạt mới ngày 15/02'),
(2, 3, 'Vòi nước rò rỉ',   'Vòi nước trong phòng tắm rò nước liên tục',                      'HIGH',   'IN_PROGRESS', 'Thợ sẽ đến sửa ngày 25/03'),
(3, 4, 'Bóng đèn phòng khách cháy', 'Bóng đèn LED 12W bị cháy',                              'LOW',    'PENDING',     NULL),
(5, 5, 'Cửa sổ bị kẹt',    'Cửa sổ không đóng được, ảnh hưởng mùa mưa',                      'HIGH',   'PENDING',     NULL);

-- Notifications
INSERT INTO notifications (user_id, title, message, type, reference_id, is_read) VALUES
(2, 'Hóa đơn tháng 03/2026', 'Hóa đơn phòng P101 tháng 03/2026 đã được tạo với tổng tiền 2,797,500đ. Vui lòng thanh toán trước 20/03/2026.', 'BILL_CREATED', 5, FALSE),
(3, 'Hóa đơn tháng 03/2026', 'Hóa đơn phòng P102 tháng 03/2026 đã được tạo với tổng tiền 2,590,500đ.', 'BILL_CREATED', 6, FALSE),
(1, 'Thanh toán nhận được', 'Khách thuê Trần Anh Khoa vừa thanh toán 2,000,000đ cho hóa đơn tháng 03.', 'PAYMENT_RECEIVED', 4, FALSE),
(3, 'Yêu cầu sửa chữa được cập nhật', 'Yêu cầu sửa vòi nước của bạn hiện đang được xử lý. Thợ sẽ đến ngày 25/03.', 'REPAIR_UPDATE', 2, FALSE);
