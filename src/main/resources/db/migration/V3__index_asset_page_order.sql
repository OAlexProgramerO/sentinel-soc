DROP INDEX IF EXISTS sentinel.idx_assets_status_name;

CREATE INDEX idx_assets_created_id_page
    ON sentinel.assets (created_at DESC, id ASC);
