CREATE TABLE vehicles (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    license_plate    VARCHAR(20)    NOT NULL,
    parking_spot_id  BIGINT,
    sector_id        BIGINT,
    entry_time       DATETIME,
    exit_time        DATETIME,
    paid_amount      DECIMAL(10, 2),
    status           VARCHAR(20)    NOT NULL DEFAULT 'ENTRY',
    PRIMARY KEY (id),
    UNIQUE KEY uk_vehicles_license_plate (license_plate),
    INDEX idx_vehicles_status (status),
    CONSTRAINT fk_vehicles_parking_spot FOREIGN KEY (parking_spot_id) REFERENCES parking_spots (id),
    CONSTRAINT fk_vehicles_sector FOREIGN KEY (sector_id) REFERENCES sectors (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
