CREATE TABLE vehicle (
	id BIGINT PRIMARY KEY,
	plate_number VARCHAR(20) NOT NULL UNIQUE,
	type VARCHAR(20) NOT NULL,
	brand VARCHAR(50) NOT NULL,
	model VARCHAR(50) NOT NULL,
	year INTEGER NOT NULL
);

INSERT INTO vehicle (id, plate_number, type, brand, model, year)
SELECT n, 'B ' || (1000 + n) || ' TST', 'CAR', 'Toyota', 'Avanza', 2020
FROM generate_series(1, 20) AS n;
