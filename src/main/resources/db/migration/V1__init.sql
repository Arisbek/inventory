CREATE TABLE categories (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE products (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    category_id BIGINT       NOT NULL REFERENCES categories (id)
);

CREATE TABLE inventory (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT  NOT NULL UNIQUE REFERENCES products (id) ON DELETE CASCADE,
    stock      INTEGER NOT NULL CHECK (stock >= 0)
);

CREATE TABLE orders (
    id         BIGSERIAL PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE order_lines (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT  NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id BIGINT  NOT NULL REFERENCES products (id),
    quantity   INTEGER NOT NULL CHECK (quantity > 0)
);
