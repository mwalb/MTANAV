-- V15 Tanzania Taxonomy Table & Indexes

CREATE TABLE IF NOT EXISTS categories (
    id BIGSERIAL PRIMARY KEY,
    parent_id BIGINT REFERENCES categories(id) ON DELETE CASCADE,
    entity_type VARCHAR(20) NOT NULL,
    level INT NOT NULL,
    name_en VARCHAR(120) NOT NULL,
    name_sw VARCHAR(120) NOT NULL,
    search_keywords TEXT
);

CREATE INDEX IF NOT EXISTS idx_categories_entity_type_level ON categories (entity_type, level);
CREATE INDEX IF NOT EXISTS idx_categories_parent_id ON categories (parent_id);
CREATE INDEX IF NOT EXISTS idx_categories_search_keywords_lower ON categories (LOWER(search_keywords));
CREATE INDEX IF NOT EXISTS idx_categories_name_en_lower ON categories (LOWER(name_en));
CREATE INDEX IF NOT EXISTS idx_categories_name_sw_lower ON categories (LOWER(name_sw));
CREATE INDEX IF NOT EXISTS idx_categories_search_keywords_gin ON categories USING gin (to_tsvector('simple', COALESCE(search_keywords, '')));
