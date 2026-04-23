-- ============================================================
-- SQL Script: Khởi tạo dữ liệu cho Flash Sale iPhone 15
-- ============================================================
-- Database: db_join_orm_cntt2
-- Thực thi script này sau khi ứng dụng khởi động lần đầu

-- 1. Xóa dữ liệu cũ (nếu có)
DELETE FROM orders;
DELETE FROM products;

-- 2. Tạo sản phẩm iPhone 15
INSERT INTO products (name, stock, price, version, created_at, updated_at) VALUES
(
    'iPhone 15',
    5,
    999.99,
    0,
    NOW(),
    NOW()
);

-- 3. Kiểm tra dữ liệu
SELECT * FROM products;
SELECT COUNT(*) as product_count FROM products;

-- 4. Xem cấu trúc bảng
DESCRIBE products;
DESCRIBE orders;

-- Notes:
-- - stock = 5: Số lượng hàng trong Flash Sale
-- - price = 999.99: Giá iPhone 15
-- - version = 0: Cho Optimistic Lock (nếu cần)
-- - created_at, updated_at: Thời gian tạo/cập nhật
