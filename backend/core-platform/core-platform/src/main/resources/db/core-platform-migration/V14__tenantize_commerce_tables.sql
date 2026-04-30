-- V14__tenantize_commerce_tables.sql
-- Add tenant isolation to commerce tables without changing schema names.

BEGIN;

INSERT INTO core_schema.tenant (tenant_id, metadata, created_at)
VALUES (
    '00000000-0000-0000-0000-000000000001'::uuid,
    '{"name":"Fake Commerce Tenant","type":"system","purpose":"local-development"}'::jsonb,
    NOW()
)
ON CONFLICT (tenant_id) DO NOTHING;

ALTER TABLE commerce_schema.product ADD COLUMN tenant_id uuid;
ALTER TABLE commerce_schema.inventory ADD COLUMN tenant_id uuid;
ALTER TABLE commerce_schema.cart ADD COLUMN tenant_id uuid;
ALTER TABLE commerce_schema.orders ADD COLUMN tenant_id uuid;
ALTER TABLE commerce_schema.cart_item ADD COLUMN tenant_id uuid;
ALTER TABLE commerce_schema.order_item ADD COLUMN tenant_id uuid;

UPDATE commerce_schema.product
SET tenant_id = '00000000-0000-0000-0000-000000000001'::uuid
WHERE tenant_id IS NULL;

UPDATE commerce_schema.inventory
SET tenant_id = '00000000-0000-0000-0000-000000000001'::uuid
WHERE tenant_id IS NULL;

UPDATE commerce_schema.cart
SET tenant_id = '00000000-0000-0000-0000-000000000001'::uuid
WHERE tenant_id IS NULL;

UPDATE commerce_schema.orders
SET tenant_id = '00000000-0000-0000-0000-000000000001'::uuid
WHERE tenant_id IS NULL;

UPDATE commerce_schema.cart_item
SET tenant_id = COALESCE(
    (SELECT c.tenant_id FROM commerce_schema.cart c WHERE c.cart_id = commerce_schema.cart_item.cart_id),
    '00000000-0000-0000-0000-000000000001'::uuid
)
WHERE tenant_id IS NULL;

UPDATE commerce_schema.order_item
SET tenant_id = COALESCE(
    (SELECT o.tenant_id FROM commerce_schema.orders o WHERE o.order_id = commerce_schema.order_item.order_id),
    '00000000-0000-0000-0000-000000000001'::uuid
)
WHERE tenant_id IS NULL;

ALTER TABLE commerce_schema.product ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE commerce_schema.inventory ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE commerce_schema.cart ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE commerce_schema.orders ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE commerce_schema.cart_item ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE commerce_schema.order_item ALTER COLUMN tenant_id SET NOT NULL;

ALTER TABLE commerce_schema.product
    ADD CONSTRAINT fk_product_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.inventory
    ADD CONSTRAINT fk_inventory_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.cart
    ADD CONSTRAINT fk_cart_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.orders
    ADD CONSTRAINT fk_orders_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.cart_item
    ADD CONSTRAINT fk_cart_item_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.order_item
    ADD CONSTRAINT fk_order_item_tenant
    FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant (tenant_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.product
    ADD CONSTRAINT uq_product_tenant_product UNIQUE (tenant_id, product_id);

ALTER TABLE commerce_schema.cart
    ADD CONSTRAINT uq_cart_tenant_cart UNIQUE (tenant_id, cart_id);

ALTER TABLE commerce_schema.orders
    ADD CONSTRAINT uq_orders_tenant_order UNIQUE (tenant_id, order_id);

ALTER TABLE commerce_schema.cart_item
    ADD CONSTRAINT fk_cart_item_tenant_cart
    FOREIGN KEY (tenant_id, cart_id) REFERENCES commerce_schema.cart (tenant_id, cart_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.cart_item
    ADD CONSTRAINT fk_cart_item_tenant_product
    FOREIGN KEY (tenant_id, product_id) REFERENCES commerce_schema.product (tenant_id, product_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.order_item
    ADD CONSTRAINT fk_order_item_tenant_order
    FOREIGN KEY (tenant_id, order_id) REFERENCES commerce_schema.orders (tenant_id, order_id)
    DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE commerce_schema.order_item
    ADD CONSTRAINT fk_order_item_tenant_product
    FOREIGN KEY (tenant_id, product_id) REFERENCES commerce_schema.product (tenant_id, product_id)
    DEFERRABLE INITIALLY IMMEDIATE;

CREATE INDEX IF NOT EXISTS idx_product_tenant_id ON commerce_schema.product (tenant_id);
CREATE INDEX IF NOT EXISTS idx_product_tenant_product ON commerce_schema.product (tenant_id, product_id);

CREATE INDEX IF NOT EXISTS idx_inventory_tenant_id ON commerce_schema.inventory (tenant_id);
CREATE INDEX IF NOT EXISTS idx_inventory_tenant_product ON commerce_schema.inventory (tenant_id, product_id);

CREATE INDEX IF NOT EXISTS idx_cart_tenant_id ON commerce_schema.cart (tenant_id);
CREATE INDEX IF NOT EXISTS idx_cart_tenant_cart ON commerce_schema.cart (tenant_id, cart_id);

CREATE INDEX IF NOT EXISTS idx_orders_tenant_id ON commerce_schema.orders (tenant_id);
CREATE INDEX IF NOT EXISTS idx_orders_tenant_order ON commerce_schema.orders (tenant_id, order_id);

CREATE INDEX IF NOT EXISTS idx_cart_item_tenant_id ON commerce_schema.cart_item (tenant_id);
CREATE INDEX IF NOT EXISTS idx_cart_item_tenant_cart ON commerce_schema.cart_item (tenant_id, cart_id);
CREATE INDEX IF NOT EXISTS idx_cart_item_tenant_product ON commerce_schema.cart_item (tenant_id, product_id);

CREATE INDEX IF NOT EXISTS idx_order_item_tenant_id ON commerce_schema.order_item (tenant_id);
CREATE INDEX IF NOT EXISTS idx_order_item_tenant_order ON commerce_schema.order_item (tenant_id, order_id);
CREATE INDEX IF NOT EXISTS idx_order_item_tenant_product ON commerce_schema.order_item (tenant_id, product_id);

ALTER TABLE commerce_schema.product ENABLE ROW LEVEL SECURITY;
ALTER TABLE commerce_schema.inventory ENABLE ROW LEVEL SECURITY;
ALTER TABLE commerce_schema.cart ENABLE ROW LEVEL SECURITY;
ALTER TABLE commerce_schema.orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE commerce_schema.cart_item ENABLE ROW LEVEL SECURITY;
ALTER TABLE commerce_schema.order_item ENABLE ROW LEVEL SECURITY;

CREATE POLICY product_tenant_isolation
    ON commerce_schema.product FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

CREATE POLICY inventory_tenant_isolation
    ON commerce_schema.inventory FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

CREATE POLICY cart_tenant_isolation
    ON commerce_schema.cart FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

CREATE POLICY orders_tenant_isolation
    ON commerce_schema.orders FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

CREATE POLICY cart_item_tenant_isolation
    ON commerce_schema.cart_item FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

CREATE POLICY order_item_tenant_isolation
    ON commerce_schema.order_item FOR ALL
    USING (tenant_id = current_setting('app.tenant_id')::uuid)
    WITH CHECK (tenant_id = current_setting('app.tenant_id')::uuid);

COMMIT;