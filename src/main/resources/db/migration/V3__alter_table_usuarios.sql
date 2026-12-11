ALTER TABLE usuarios ADD COLUMN github_id BIGINT;
ALTER TABLE usuarios ADD CONSTRAINT usuarios_github_id_unico UNIQUE (github_id);