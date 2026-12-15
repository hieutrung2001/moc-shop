CREATE TABLE IF NOT EXISTS inventory_stock (
  product_id BIGINT PRIMARY KEY,
  product_name VARCHAR(200) NOT NULL,
  available_quantity INTEGER NOT NULL CHECK (available_quantity >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO inventory_stock(product_id, product_name, available_quantity) VALUES
 (1, 'Tai nghe không dây', 25),
 (2, 'Bình giữ nhiệt', 40),
 (3, 'Balo tối giản', 15),
 (4, 'Đèn bàn LED', 20)
ON CONFLICT (product_id) DO NOTHING;
