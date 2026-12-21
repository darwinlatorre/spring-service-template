CREATE TABLE products (
    id UUID PRIMARY KEY,
    sku VARCHAR(64) NOT NULL UNIQUE CHECK (length(btrim(sku)) > 0),
    name VARCHAR(200) NOT NULL CHECK (length(btrim(name)) > 0),
    price NUMERIC(12, 2) NOT NULL CHECK (price >= 0)
);
