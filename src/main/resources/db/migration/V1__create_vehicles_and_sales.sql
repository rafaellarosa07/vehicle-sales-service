CREATE TABLE vehicles (
    id               UUID PRIMARY KEY,
    brand            VARCHAR(60)              NOT NULL,
    model            VARCHAR(60)              NOT NULL,
    manufacture_year INTEGER                  NOT NULL,
    color            VARCHAR(60)              NOT NULL,
    price            NUMERIC(12, 2)           NOT NULL,
    status           VARCHAR(10)              NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_vehicles_status_price ON vehicles (status, price);

CREATE TABLE sales (
    id           UUID PRIMARY KEY,
    vehicle_id   UUID                     NOT NULL REFERENCES vehicles (id),
    buyer_cpf    VARCHAR(11)              NOT NULL,
    sale_date    DATE                     NOT NULL,
    price        NUMERIC(12, 2)           NOT NULL,
    payment_code UUID                     NOT NULL UNIQUE,
    status       VARCHAR(10)              NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_sales_vehicle ON sales (vehicle_id);
CREATE INDEX idx_sales_status_price ON sales (status, price);
