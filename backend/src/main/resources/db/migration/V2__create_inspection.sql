CREATE TABLE inspection (
	id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
	vehicle_id BIGINT NOT NULL REFERENCES vehicle (id),
	client_id UUID UNIQUE,
	inspector_name VARCHAR(100) NOT NULL,
	has_key BOOLEAN NOT NULL,
	status VARCHAR(20) NOT NULL,
	version INTEGER NOT NULL DEFAULT 1,
	created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
	updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
