-- V13__seed_sample_products.sql
-- Add sample products and inventory for demonstration and testing

-- Insert sample products into commerce_schema.product
INSERT INTO commerce_schema.product (product_id, name, description, price, category, attributes, created_at)
VALUES
    ('550e8400-e29b-41d4-a716-446655440001'::uuid, 'Wireless Headphones', 'Premium noise-cancelling wireless headphones with 30-hour battery life', 8999.00, 'electronics', '{"brand":"AudioTech","color":"black","warranty_months":12}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440002'::uuid, 'USB-C Charging Cable', 'Fast charging 3m USB-C cable compatible with all devices', 599.00, 'electronics', '{"length_cm":300,"compatibility":"universal","material":"nylon"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440003'::uuid, 'Smartphone Screen Protector', 'Tempered glass screen protector with 9H hardness', 299.00, 'electronics', '{"fits_models":"universal","pack_qty":2,"material":"tempered glass"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440004'::uuid, 'Designer T-Shirt', 'Premium cotton t-shirt with modern print design', 1299.00, 'fashion', '{"material":"100% cotton","sizes":"XS-XXL","care":"cold wash only"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440005'::uuid, 'Running Shoes', 'Comfortable running shoes with cushioned sole', 3999.00, 'fashion', '{"brand":"SportMax","material":"mesh+rubber","water_resistant":true}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440006'::uuid, 'Stainless Steel Water Bottle', 'Double-walled insulated water bottle keeps drinks hot/cold for 12 hours', 899.00, 'home', '{"capacity_ml":1000,"material":"stainless steel","color_options":"silver,black,blue"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440007'::uuid, 'LED Desk Lamp', 'Energy-efficient LED desk lamp with adjustable brightness', 1599.00, 'home', '{"wattage":15,"color_temp_k":"3000-6500","dimmable":true}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440008'::uuid, 'Kitchen Knife Set', 'Professional 5-piece kitchen knife set with storage block', 4999.00, 'home', '{"piece_count":5,"material":"german stainless steel","includes_storage":true}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440009'::uuid, 'Face Moisturizer', 'Hydrating face moisturizer with SPF 30 and vitamin C', 1199.00, 'beauty', '{"spf":30,"skin_type":"all types","bottle_ml":50}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440010'::uuid, 'Hair Serum', 'Nourishing hair serum for smooth and shiny hair', 699.00, 'beauty', '{"ingredients":"argan oil, keratin","suitable_for":"all hair types","bottle_ml":30}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440011'::uuid, 'Yoga Mat', 'Non-slip yoga mat with carrying strap and alignment lines', 1299.00, 'sports', '{"material":"natural rubber","thickness_mm":6,"color":"purple"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440012'::uuid, 'Dumbbells Set', 'Adjustable dumbbells set 5kg-25kg with stand', 15999.00, 'sports', '{"min_weight_kg":5,"max_weight_kg":25,"pieces":6}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440013'::uuid, 'The Great Gatsby', 'Classic novel by F. Scott Fitzgerald', 399.00, 'books', '{"author":"F. Scott Fitzgerald","pages":180,"language":"English","genre":"Fiction"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440014'::uuid, 'Atomic Habits', 'Transform your habits with practical strategies', 599.00, 'books', '{"author":"James Clear","pages":320,"language":"English","genre":"Self-Help"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440015'::uuid, 'Ballpoint Pens Pack', 'Set of 10 premium ballpoint pens with smooth writing', 249.00, 'stationery', '{"pen_count":10,"ink_color":"blue","material":"plastic"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440016'::uuid, 'A4 Notebook', 'Ruled A4 notebook with 200 pages, hardcover', 349.00, 'stationery', '{"pages":200,"size":"A4","ruled":"yes","paper_gsm":80}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440017'::uuid, 'Desk Organizer', 'Wooden desk organizer with multiple compartments', 799.00, 'home', '{"material":"bamboo wood","compartments":5,"color":"natural"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440018'::uuid, 'Portable Power Bank', '20000mAh portable power bank with fast charging', 2199.00, 'electronics', '{"capacity_mah":20000,"output_ports":2,"fast_charge":true}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440019'::uuid, 'Winter Jacket', 'Warm winter jacket with waterproof coating', 5999.00, 'fashion', '{"material":"polyester+fleece","waterproof":true,"sizes":"S-XXL"}', NOW()),
    ('550e8400-e29b-41d4-a716-446655440020'::uuid, 'Vitamin C Tablets', 'High-potency vitamin C supplement (500mg)', 449.00, 'beauty', '{"strength_mg":500,"tablet_count":60,"vegan":"yes"}', NOW())
ON CONFLICT (product_id) DO NOTHING;

-- Insert inventory for sample products
-- Varying stock quantities to show different stock states (IN_STOCK, LOW_STOCK, OUT_OF_STOCK)
INSERT INTO commerce_schema.inventory (product_id, stock, updated_at)
VALUES
    ('550e8400-e29b-41d4-a716-446655440001'::uuid, 45, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440002'::uuid, 150, NOW()),     -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440003'::uuid, 8, NOW()),       -- LOW_STOCK
    ('550e8400-e29b-41d4-a716-446655440004'::uuid, 0, NOW()),       -- OUT_OF_STOCK
    ('550e8400-e29b-41d4-a716-446655440005'::uuid, 32, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440006'::uuid, 95, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440007'::uuid, 5, NOW()),       -- LOW_STOCK
    ('550e8400-e29b-41d4-a716-446655440008'::uuid, 18, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440009'::uuid, 3, NOW()),       -- LOW_STOCK
    ('550e8400-e29b-41d4-a716-446655440010'::uuid, 0, NOW()),       -- OUT_OF_STOCK
    ('550e8400-e29b-41d4-a716-446655440011'::uuid, 62, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440012'::uuid, 10, NOW()),      -- LOW_STOCK
    ('550e8400-e29b-41d4-a716-446655440013'::uuid, 125, NOW()),     -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440014'::uuid, 89, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440015'::uuid, 200, NOW()),     -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440016'::uuid, 7, NOW()),       -- LOW_STOCK
    ('550e8400-e29b-41d4-a716-446655440017'::uuid, 42, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440018'::uuid, 55, NOW()),      -- IN_STOCK
    ('550e8400-e29b-41d4-a716-446655440019'::uuid, 0, NOW()),       -- OUT_OF_STOCK
    ('550e8400-e29b-41d4-a716-446655440020'::uuid, 15, NOW())      -- IN_STOCK
ON CONFLICT (product_id) DO NOTHING;
