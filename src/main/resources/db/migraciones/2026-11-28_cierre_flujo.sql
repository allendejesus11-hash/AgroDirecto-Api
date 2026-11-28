-- Ejecutar en la BD existente después del respaldo. No elimina registros.
ALTER TABLE carga ADD COLUMN IF NOT EXISTS latitud_destino DOUBLE PRECISION, ADD COLUMN IF NOT EXISTS longitud_destino DOUBLE PRECISION;
DO $$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_carga_destino' AND conrelid='carga'::regclass) THEN
ALTER TABLE carga ADD CONSTRAINT ck_carga_destino CHECK ((latitud_destino IS NULL AND longitud_destino IS NULL) OR (latitud_destino IS NOT NULL AND longitud_destino IS NOT NULL AND latitud_destino BETWEEN -90 AND 90 AND longitud_destino BETWEEN -180 AND 180)); END IF; END $$;
-- Las solicitudes existentes se conservan. Los nuevos chats se solicitan desde la aplicación.

ALTER TABLE precio_mercado ADD COLUMN IF NOT EXISTS fuente VARCHAR(500);
