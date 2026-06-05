INSERT INTO garages (created_at, updated_at)
VALUES (NOW(), NOW());

INSERT INTO sectors (name, base_price, max_capacity, garage_id)
VALUES ('A', 10.00, 10, 1),
       ('B', 15.00, 8, 1),
       ('C', 20.00, 5, 1);

-- Parking spots for sector A (id=1)
INSERT INTO parking_spots (sector_id, garage_id, lat, lng, is_occupied)
VALUES (1, 1, -23.561684, -46.655981, false),
       (1, 1, -23.561784, -46.656081, false),
       (1, 1, -23.561884, -46.656181, false),
       (1, 1, -23.561984, -46.656281, false),
       (1, 1, -23.562084, -46.656381, false),
       (1, 1, -23.562184, -46.656481, false),
       (1, 1, -23.562284, -46.656581, false),
       (1, 1, -23.562384, -46.656681, false),
       (1, 1, -23.562484, -46.656781, false),
       (1, 1, -23.562584, -46.656881, false);

-- Parking spots for sector B (id=2)
INSERT INTO parking_spots (sector_id, garage_id, lat, lng, is_occupied)
VALUES (2, 1, -23.561684, -46.657981, false),
       (2, 1, -23.561784, -46.658081, false),
       (2, 1, -23.561884, -46.658181, false),
       (2, 1, -23.561984, -46.658281, false),
       (2, 1, -23.562084, -46.658381, false),
       (2, 1, -23.562184, -46.658481, false),
       (2, 1, -23.562284, -46.658581, false),
       (2, 1, -23.562384, -46.658681, false);

-- Parking spots for sector C (id=3)
INSERT INTO parking_spots (sector_id, garage_id, lat, lng, is_occupied)
VALUES (3, 1, -23.561684, -46.659981, false),
       (3, 1, -23.561784, -46.660081, false),
       (3, 1, -23.561884, -46.660181, false),
       (3, 1, -23.561984, -46.660281, false),
       (3, 1, -23.562084, -46.660381, false);
