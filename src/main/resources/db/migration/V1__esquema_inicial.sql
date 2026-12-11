-- Esquema inicial de api-got. Flyway es el único dueño del esquema (ddl-auto=none).

CREATE TABLE driver (
    id             UUID         PRIMARY KEY,
    name           VARCHAR(150) NOT NULL,
    license_number VARCHAR(50)  NOT NULL,
    active         BOOLEAN      NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    version        BIGINT       NOT NULL,
    CONSTRAINT uk_driver_license_number UNIQUE (license_number)
);

CREATE INDEX idx_driver_active ON driver (active);

CREATE TABLE transport_order (
    id          UUID         PRIMARY KEY,
    status      VARCHAR(20)  NOT NULL,
    origin      VARCHAR(200) NOT NULL,
    destination VARCHAR(200) NOT NULL,
    driver_id   UUID,
    assigned_at TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    version     BIGINT       NOT NULL,
    CONSTRAINT ck_transport_order_status CHECK (status IN ('CREATED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED')),
    CONSTRAINT fk_transport_order_driver FOREIGN KEY (driver_id) REFERENCES driver (id)
);

CREATE INDEX idx_transport_order_status ON transport_order (status);
CREATE INDEX idx_transport_order_created_at ON transport_order (created_at);
CREATE INDEX idx_transport_order_driver ON transport_order (driver_id);

CREATE TABLE assignment_file (
    id                UUID         PRIMARY KEY,
    order_id          UUID         NOT NULL,
    category          VARCHAR(20)  NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    storage_key       VARCHAR(300) NOT NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_assignment_file_storage_key UNIQUE (storage_key),
    CONSTRAINT ck_assignment_file_category CHECK (category IN ('DOCUMENT', 'IMAGE')),
    CONSTRAINT fk_assignment_file_order FOREIGN KEY (order_id) REFERENCES transport_order (id)
);

CREATE INDEX idx_assignment_file_order ON assignment_file (order_id);
