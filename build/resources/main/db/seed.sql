-- =============================================================================
-- SmartStay Manager - Seed Data
-- 20 phòng mẫu với các trạng thái phân bổ đa dạng
-- Trạng thái: Trong=12, DaDat=5, DangDon=3
-- =============================================================================

INSERT INTO phong (tenphong, loaiphong, gia, trangthai, tang, ghichu) VALUES
-- ===== Tầng 1 (Standard) =====
('Phong 101', 'Standard', 350000,  'Trong',   1, NULL),
('Phong 102', 'Standard', 350000,  'DaDat',   1, 'Khach VIP'),
('Phong 103', 'Standard', 350000,  'Trong',   1, NULL),
('Phong 104', 'Standard', 350000,  'DangDon', 1, 'Vua check-out'),
('Phong 105', 'Standard', 350000,  'Trong',   1, NULL),

-- ===== Tầng 2 (Deluxe) =====
('Phong 201', 'Deluxe',   550000,  'Trong',   2, 'View sân vườn'),
('Phong 202', 'Deluxe',   550000,  'DaDat',   2, NULL),
('Phong 203', 'Deluxe',   550000,  'Trong',   2, NULL),
('Phong 204', 'Deluxe',   660000,  'DaDat',   2, 'Phong goc'),
('Phong 205', 'Deluxe',   550000,  'DangDon', 2, NULL),

-- ===== Tầng 3 (Deluxe nâng cao) =====
('Phong 301', 'Deluxe',   600000,  'Trong',   3, NULL),
('Phong 302', 'Deluxe',   600000,  'DaDat',   3, 'Dat truoc 3 thang'),
('Phong 303', 'Deluxe',   600000,  'Trong',   3, NULL),
('Phong 304', 'Deluxe',   600000,  'Trong',   3, 'View ho boi'),
('Phong 305', 'Deluxe',   600000,  'DaDat',  3, NULL),

-- ===== Tầng 4 (Suite) =====
('Phong 401', 'Suite',    1200000, 'Trong',   4, 'Jacuzzi'),
('Phong 402', 'Suite',    1200000, 'DaDat',   4, 'Honeymoon suite'),
('Phong 403', 'Suite',    1500000, 'Trong',   4, 'Presidential'),
('Phong 404', 'Suite',    1200000, 'DangDon', 4, NULL),
('Phong 405', 'Suite',    1200000, 'Trong',   4, 'View thanh pho');

-- =============================================================================
-- Seed thành viên mẫu
-- =============================================================================
INSERT INTO thanhvien (hoten, sdt, email, hangthe) VALUES
('Nguyen Van An',   '0901234567', 'an.nguyen@email.com',   'Gold'),
('Tran Thi Bich',   '0912345678', 'bich.tran@email.com',   'Silver'),
('Le Van Cuong',    '0923456789', 'cuong.le@email.com',    'Thuong'),
('Pham Thi Dung',   '0934567890', 'dung.pham@email.com',   'Silver'),
('Hoang Van Em',    '0945678901', 'em.hoang@email.com',    'Gold');
