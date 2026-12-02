ALTER TABLE sessao_usuario ALTER COLUMN token_hash TYPE VARCHAR(64);
ALTER TABLE redefinicao_senha ALTER COLUMN token_hash TYPE VARCHAR(64);
ALTER TABLE verificacao_email ALTER COLUMN token_hash TYPE VARCHAR(64);