CREATE INDEX idx_inspection_status_updated_at ON inspection (status, updated_at DESC, id);
