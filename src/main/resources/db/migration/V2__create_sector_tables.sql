CREATE TABLE sectors (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    name         VARCHAR(50)    NOT NULL,
    base_price   DECIMAL(10, 2) NOT NULL,
    max_capacity INT            NOT NULL,
    garage_id    BIGINT         NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sectors_name (name),
    CONSTRAINT fk_sectors_garage FOREIGN KEY (garage_id) REFERENCES garages (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
