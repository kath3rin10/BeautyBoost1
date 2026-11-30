-- Ejecutar SOLO si tu base ya existia sin las columnas de Wompi.
-- (script_beauty_boost_FINAL.sql ya las incluye en una instalacion nueva.)
USE script_beauty_boost;

ALTER TABLE pedido
  ADD COLUMN wompi_reference VARCHAR(100) NULL UNIQUE,
  ADD COLUMN wompi_status VARCHAR(40) NULL,
  ADD COLUMN wompi_transaction_id VARCHAR(120) NULL UNIQUE,
  ADD COLUMN metodo_pago VARCHAR(50) NULL;

ALTER TABLE pago
  ADD COLUMN wompi_transaction_id VARCHAR(120) NULL UNIQUE,
  ADD COLUMN wompi_status VARCHAR(40) NULL;

-- El pago con Wompi se registra con el metodo id 3 ('Wompi').
INSERT INTO metodo_de_pago (descripcion_metodo_de_pago)
SELECT 'Wompi' WHERE NOT EXISTS (SELECT 1 FROM metodo_de_pago WHERE descripcion_metodo_de_pago='Wompi');
