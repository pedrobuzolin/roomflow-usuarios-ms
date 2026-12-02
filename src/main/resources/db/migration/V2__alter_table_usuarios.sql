ALTER TABLE usuarios ADD COLUMN senha_hash VARCHAR(100);
ALTER TABLE usuarios ADD COLUMN perfil VARCHAR(20) NOT NULL DEFAULT 'USER';
ALTER TABLE usuarios ADD CONSTRAINT usuarios_perfil_valido CHECK (perfil IN ('USER', 'ADMIN'));