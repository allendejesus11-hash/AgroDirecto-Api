-- PostgreSQL 16. Conserva lotes, chats, calificaciones y datos existentes.
BEGIN;
ALTER TABLE lote ADD COLUMN IF NOT EXISTS codigo_entrega VARCHAR(16);
ALTER TABLE lote ALTER COLUMN codigo_entrega SET DEFAULT upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 16));
UPDATE lote SET codigo_entrega = upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 16)) WHERE codigo_entrega IS NULL;
ALTER TABLE lote ALTER COLUMN codigo_entrega SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_lote_codigo_entrega ON lote(codigo_entrega);
COMMIT;
