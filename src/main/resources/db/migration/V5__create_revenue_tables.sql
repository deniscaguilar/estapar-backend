CREATE TABLE revenues (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    sector_id    BIGINT         NOT NULL,
    vehicle_id   BIGINT         NOT NULL,
    amount       DECIMAL(10, 2) NOT NULL,
    revenue_date DATE           NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_revenues_sector_date (sector_id, revenue_date),
    INDEX idx_revenues_vehicle (vehicle_id),
    CONSTRAINT fk_revenues_sector FOREIGN KEY (sector_id) REFERENCES sectors (id),
    CONSTRAINT fk_revenues_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
