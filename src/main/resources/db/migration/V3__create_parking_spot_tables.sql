CREATE TABLE parking_spots (
    id          BIGINT  NOT NULL AUTO_INCREMENT,
    sector_id   BIGINT  NOT NULL,
    garage_id   BIGINT  NOT NULL,
    lat         DOUBLE  NOT NULL,
    lng         DOUBLE  NOT NULL,
    is_occupied BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    INDEX idx_parking_spots_sector (sector_id),
    INDEX idx_parking_spots_occupied (is_occupied),
    INDEX idx_parking_spots_coordinates (lat, lng),
    CONSTRAINT fk_parking_spots_sector FOREIGN KEY (sector_id) REFERENCES sectors (id),
    CONSTRAINT fk_parking_spots_garage FOREIGN KEY (garage_id) REFERENCES garages (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
