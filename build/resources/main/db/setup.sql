-- =============================================================================
-- SmartStay Manager - Script tạo database và chạy schema
-- Chạy lệnh này trong psql hoặc pgAdmin
-- =============================================================================

-- 1. Tạo database (chạy với superuser)
-- Nếu đã có database, bỏ qua bước này
CREATE DATABASE smartstay_db
    WITH
    OWNER = postgres
    ENCODING = 'UTF8'
    LC_COLLATE = 'Vietnamese_Vietnam.1258'
    LC_CTYPE = 'Vietnamese_Vietnam.1258'
    TEMPLATE = template0;

-- 2. Kết nối vào database
\c smartstay_db

-- 3. Chạy schema (copy nội dung từ schema.sql)
-- \i 'path/to/src/main/resources/db/schema.sql'

-- 4. Chạy seed data
-- \i 'path/to/src/main/resources/db/seed.sql'

-- =============================================================================
-- Hoặc chạy từng lệnh psql:
-- psql -U postgres -d smartstay_db -f src\main\resources\db\schema.sql
-- psql -U postgres -d smartstay_db -f src\main\resources\db\seed.sql
-- =============================================================================
