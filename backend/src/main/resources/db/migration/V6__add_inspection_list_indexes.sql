-- E5 tanpa filter status: filter vehicle_id saja, atau tanpa filter sama sekali.
-- V4 (status, updated_at DESC, id) hanya membantu kalau ada filter status.
-- Indeks pertama juga menjadi indeks untuk foreign key vehicle_id.
CREATE INDEX idx_inspection_vehicle_updated_at ON inspection (vehicle_id, updated_at DESC, id);
CREATE INDEX idx_inspection_updated_at ON inspection (updated_at DESC, id);
