-- Add sample products to PostgreSQL database
-- Run this SQL script against the voixdb database

INSERT INTO commerce_schema.product (product_id, name, description, price, category, attributes, created_at) VALUES
('550e8400-e29b-41d4-a716-446655440001'::uuid, 'Wireless Headphones Pro', 'Premium noise-cancelling wireless headphones with 30-hour battery life', 199.99, 'Electronics', '{"brand": "AudioMax", "warranty": "2 years"}', NOW()),
('550e8400-e29b-41d4-a716-446655440002'::uuid, 'USB-C Cable', 'High-speed USB-C cable, 6ft length', 12.99, 'Accessories', '{"length": "6ft", "color": "black"}', NOW()),
('550e8400-e29b-41d4-a716-446655440003'::uuid, 'Portable Speaker', 'Waterproof Bluetooth speaker with 360-degree sound', 79.99, 'Electronics', '{"waterproof": true, "battery": "20 hours"}', NOW()),
('550e8400-e29b-41d4-a716-446655440004'::uuid, 'Phone Stand', 'Adjustable phone stand for desk', 14.99, 'Accessories', '{"material": "aluminum", "adjustable": true}', NOW()),
('550e8400-e29b-41d4-a716-446655440005'::uuid, 'Wireless Charger Pad', 'Fast wireless charging pad for Qi-enabled devices', 24.99, 'Electronics', '{"watts": 15, "compatible": "iPhone, Samsung, Google"}', NOW()),
('550e8400-e29b-41d4-a716-446655440006'::uuid, 'Screen Protector', 'Tempered glass screen protector for phones', 9.99, 'Accessories', '{"type": "tempered glass", "pack": 2}', NOW()),
('550e8400-e29b-41d4-a716-446655440007'::uuid, 'Bluetooth Earbuds', 'True wireless earbuds with active noise cancellation', 129.99, 'Electronics', '{"noise_cancellation": true, "battery": "8 hours"}', NOW()),
('550e8400-e29b-41d4-a716-446655440008'::uuid, 'Laptop Stand', 'Ergonomic laptop cooling stand', 44.99, 'Accessories', '{"adjustable": true, "cooling": true}', NOW()),
('550e8400-e29b-41d4-a716-446655440009'::uuid, 'Mechanical Keyboard', 'RGB mechanical keyboard with custom switches', 149.99, 'Electronics', '{"switches": "Cherry MX", "rgb": true}', NOW()),
('550e8400-e29b-41d4-a716-446655440010'::uuid, 'Mouse Pad', 'Large extended mouse pad with non-slip base', 19.99, 'Accessories', '{"size": "36x12", "material": "cloth"}', NOW());

-- Add inventory for each product
INSERT INTO commerce_schema.inventory (product_id, stock, updated_at) VALUES
('550e8400-e29b-41d4-a716-446655440001'::uuid, 25, NOW()),
('550e8400-e29b-41d4-a716-446655440002'::uuid, 150, NOW()),
('550e8400-e29b-41d4-a716-446655440003'::uuid, 42, NOW()),
('550e8400-e29b-41d4-a716-446655440004'::uuid, 87, NOW()),
('550e8400-e29b-41d4-a716-446655440005'::uuid, 33, NOW()),
('550e8400-e29b-41d4-a716-446655440006'::uuid, 200, NOW()),
('550e8400-e29b-41d4-a716-446655440007'::uuid, 51, NOW()),
('550e8400-e29b-41d4-a716-446655440008'::uuid, 16, NOW()),
('550e8400-e29b-41d4-a716-446655440009'::uuid, 8, NOW()),
('550e8400-e29b-41d4-a716-446655440010'::uuid, 120, NOW());

-- Verify products were added
SELECT COUNT(*) as total_products FROM commerce_schema.product;
SELECT name, price, category, stock FROM commerce_schema.product 
JOIN commerce_schema.inventory USING (product_id) 
ORDER BY name;
