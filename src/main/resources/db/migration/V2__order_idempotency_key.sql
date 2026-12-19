ALTER TABLE orders ADD COLUMN idempotency_key VARCHAR(100);

UPDATE orders SET idempotency_key = 'legacy-' || id;

ALTER TABLE orders ALTER COLUMN idempotency_key SET NOT NULL;

ALTER TABLE orders ADD CONSTRAINT orders_idempotency_key_unique UNIQUE (idempotency_key);
