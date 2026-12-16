CREATE INDEX idx_events_published_date ON events(starts_at, id) WHERE status = 'PUBLISHED';
CREATE INDEX idx_events_locality_date ON events(locality_id, starts_at);
CREATE INDEX idx_sports_category ON sports(category, id);
CREATE INDEX idx_postal_code_locality ON locality_postal_codes(postal_code, locality_id, municipality_id);
