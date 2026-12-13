CREATE TABLE inspection_item (
	id BIGSERIAL PRIMARY KEY,
	inspection_id BIGINT NOT NULL REFERENCES inspection (id) ON DELETE CASCADE,
	point_code VARCHAR(50) NOT NULL,
	condition VARCHAR(20) NOT NULL,
	note TEXT,
	photo_refs TEXT[] NOT NULL DEFAULT '{}',
	UNIQUE (inspection_id, point_code)
);
