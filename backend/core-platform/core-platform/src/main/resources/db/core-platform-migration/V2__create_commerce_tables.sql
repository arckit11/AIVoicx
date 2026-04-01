CREATE SCHEMA "identity_schema";

CREATE SCHEMA "core_schema";

CREATE SCHEMA "commerce_schema";

CREATE TABLE "identity_schema"."users" (
  "user_id" uuid PRIMARY KEY,
  "tenant_id" uuid,
  "email" varchar UNIQUE NOT NULL,
  "phone" varchar,
  "password_hash" text NOT NULL,
  "status" varchar,
  "created_at" timestamp,
  "updated_at" timestamp
);

CREATE TABLE "core_schema"."tenant" (
  "tenant_id" uuid PRIMARY KEY,
  "metadata" jsonb,
  "created_at" timestamp
);

CREATE TABLE "core_schema"."session" (
  "session_id" uuid PRIMARY KEY,
  "tenant_id" uuid,
  "user_id" uuid,
  "status" varchar,
  "created_at" timestamp,
  "updated_at" timestamp
);

CREATE TABLE "core_schema"."conversation_turn" (
  "turn_id" uuid PRIMARY KEY,
  "session_id" uuid,
  "user_input" text,
  "ai_response" text,
  "created_at" timestamp
);

CREATE TABLE "core_schema"."memory_context" (
  "memory_id" uuid PRIMARY KEY,
  "session_id" uuid,
  "key" varchar,
  "value" text,
  "created_at" timestamp,
  "updated_at" timestamp
);

CREATE TABLE "core_schema"."decision_log" (
  "decision_id" uuid PRIMARY KEY,
  "session_id" uuid,
  "action_enum" varchar,
  "payload" jsonb,
  "status" varchar,
  "reason" text,
  "created_at" timestamp
);

CREATE TABLE "core_schema"."execution_log" (
  "execution_id" uuid PRIMARY KEY,
  "decision_id" uuid UNIQUE,
  "execution_status" varchar,
  "response_payload" jsonb,
  "created_at" timestamp
);

CREATE TABLE "core_schema"."event_log" (
  "event_id" uuid PRIMARY KEY,
  "session_id" uuid,
  "event_type" varchar,
  "payload" jsonb,
  "created_at" timestamp
);

CREATE TABLE "commerce_schema"."product" (
  "product_id" uuid PRIMARY KEY,
  "name" varchar,
  "description" text,
  "price" decimal,
  "category" varchar,
  "attributes" jsonb,
  "created_at" timestamp
);

CREATE TABLE "commerce_schema"."inventory" (
  "product_id" uuid PRIMARY KEY,
  "stock" int,
  "updated_at" timestamp
);

CREATE TABLE "commerce_schema"."cart" (
  "cart_id" uuid PRIMARY KEY,
  "user_id" uuid,
  "created_at" timestamp,
  "updated_at" timestamp
);

CREATE TABLE "commerce_schema"."cart_item" (
  "cart_item_id" uuid PRIMARY KEY,
  "cart_id" uuid,
  "product_id" uuid,
  "quantity" int,
  "price_snapshot" decimal
);

CREATE TABLE "commerce_schema"."orders" (
  "order_id" uuid PRIMARY KEY,
  "user_id" uuid,
  "total_amount" decimal,
  "status" varchar,
  "created_at" timestamp
);

CREATE TABLE "commerce_schema"."order_item" (
  "order_item_id" uuid PRIMARY KEY,
  "order_id" uuid,
  "product_id" uuid,
  "quantity" int,
  "price" decimal
);

ALTER TABLE "core_schema"."session" ADD FOREIGN KEY ("tenant_id") REFERENCES "core_schema"."tenant" ("tenant_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "core_schema"."conversation_turn" ADD FOREIGN KEY ("session_id") REFERENCES "core_schema"."session" ("session_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "core_schema"."memory_context" ADD FOREIGN KEY ("session_id") REFERENCES "core_schema"."session" ("session_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "core_schema"."decision_log" ADD FOREIGN KEY ("session_id") REFERENCES "core_schema"."session" ("session_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "core_schema"."execution_log" ADD FOREIGN KEY ("decision_id") REFERENCES "core_schema"."decision_log" ("decision_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "core_schema"."event_log" ADD FOREIGN KEY ("session_id") REFERENCES "core_schema"."session" ("session_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "commerce_schema"."inventory" ADD FOREIGN KEY ("product_id") REFERENCES "commerce_schema"."product" ("product_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "commerce_schema"."cart_item" ADD FOREIGN KEY ("cart_id") REFERENCES "commerce_schema"."cart" ("cart_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "commerce_schema"."cart_item" ADD FOREIGN KEY ("product_id") REFERENCES "commerce_schema"."product" ("product_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "commerce_schema"."order_item" ADD FOREIGN KEY ("order_id") REFERENCES "commerce_schema"."orders" ("order_id") DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE "commerce_schema"."order_item" ADD FOREIGN KEY ("product_id") REFERENCES "commerce_schema"."product" ("product_id") DEFERRABLE INITIALLY IMMEDIATE;
