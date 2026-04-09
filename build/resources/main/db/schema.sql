-- =============================================================================
-- SmartStay Manager - Database Schema
-- PostgreSQL 15+
-- Encoding: UTF8 | Collate: vi_VN.UTF-8 (hoặc C)
-- Tên bảng/cột: tiếng Việt không dấu (theo KEY DECISIONS)
-- =============================================================================

-- Xóa bảng cũ nếu tồn tại (thứ tự ngược với FK dependencies)
DROP TABLE IF EXISTS datphong CASCADE;
DROP TABLE IF EXISTS thanhvien CASCADE;
DROP TABLE IF EXISTS phong CASCADE;

-- =============================================================================
-- Bảng: phong (Quản lý phòng)
-- =============================================================================
CREATE TABLE phong (
    maphong     SERIAL          PRIMARY KEY,
    tenphong    VARCHAR(50)     NOT NULL,
    loaiphong   VARCHAR(20)     NOT NULL DEFAULT 'Standard',
                                -- 'Standard', 'Deluxe', 'Suite'
    gia         BIGINT          NOT NULL CHECK (gia > 0),
                                -- Đơn vị: VNĐ (long long tương ứng C)
    trangthai   VARCHAR(20)     NOT NULL DEFAULT 'Trong',
                                -- 'Trong' (Trống), 'DaDat' (Đã đặt), 'DangDon' (Đang dọn)
    tang        SMALLINT        NOT NULL DEFAULT 1,
    ghichu      TEXT
);

-- =============================================================================
-- Bảng: thanhvien (Quản lý thành viên - liên quan R2)
-- =============================================================================
CREATE TABLE thanhvien (
    mathanhvien SERIAL          PRIMARY KEY,
    hoten       VARCHAR(100)    NOT NULL,
    sdt         VARCHAR(15)     UNIQUE,
    email       VARCHAR(100)    UNIQUE,
    hangthe     VARCHAR(20)     NOT NULL DEFAULT 'Thuong',
                                -- 'Thuong' (Thường), 'Silver', 'Gold'
    ngaytao     TIMESTAMP       NOT NULL DEFAULT NOW()
);

-- =============================================================================
-- Bảng: datphong (Lịch sử đặt phòng)
-- =============================================================================
CREATE TABLE datphong (
    madatphong      SERIAL          PRIMARY KEY,
    maphong         INT             NOT NULL REFERENCES phong(maphong) ON DELETE RESTRICT,
    mathanhvien     INT             REFERENCES thanhvien(mathanhvien) ON DELETE SET NULL,
    -- Thông tin thời gian
    giocheckin      TIMESTAMP       NOT NULL,
    giocheckout     TIMESTAMP,
    songay          SMALLINT        NOT NULL CHECK (songay > 0),
    -- Thông tin tài chính (lưu kết quả từ C engine - long long)
    giacoban        BIGINT          NOT NULL,
    phucapR1        BIGINT          NOT NULL DEFAULT 0,
    giamgiaR2       BIGINT          NOT NULL DEFAULT 0,
    giamgiaR3       BIGINT          NOT NULL DEFAULT 0,
    phucapR4        BIGINT          NOT NULL DEFAULT 0,
    tonghoadon      BIGINT          NOT NULL,
    -- Metadata
    trangthai       VARCHAR(20)     NOT NULL DEFAULT 'Active',
                                    -- 'Active', 'CheckedOut', 'Cancelled'
    ngaytao         TIMESTAMP       NOT NULL DEFAULT NOW()
);

-- =============================================================================
-- Indexes
-- =============================================================================
CREATE INDEX idx_phong_trangthai ON phong(trangthai);
CREATE INDEX idx_datphong_maphong ON datphong(maphong);
CREATE INDEX idx_datphong_mathanhvien ON datphong(mathanhvien);
CREATE INDEX idx_datphong_giocheckin ON datphong(giocheckin);
