-- Beauty Boost: subcategorías reales de Maquillaje
-- Compatible con la estructura actual de script_beauty_boost.
SET SQL_SAFE_UPDATES = 0; -- evita el error 1175 de MySQL Workbench


INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Bases', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Bases' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Correctores', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Correctores' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Polvos', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Polvos' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Rubores', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Rubores' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Iluminadores', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Iluminadores' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Rostro - Contornos', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Rostro - Contornos' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Ojos - Pestañinas', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Ojos - Pestañinas' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Ojos - Sombras', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Ojos - Sombras' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Ojos - Delineadores', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Ojos - Delineadores' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Ojos - Cejas', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Ojos - Cejas' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Labios - Labiales', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Labios - Labiales' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Labios - Gloss', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Labios - Gloss' AND categoria_id_categoria=2);
INSERT INTO subcategoria (nombre_subcategoria, categoria_id_categoria)
SELECT 'Labios - Delineadores', 2 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre_subcategoria='Labios - Delineadores' AND categoria_id_categoria=2);

-- Asignación por producto existente. Los productos de Novedades también reciben
-- subcategoría cuando su contenido corresponde a maquillaje, para que el filtro
-- encuentre todos los productos relacionados.
UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Bases' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%base%' OR LOWER(p.descripcion_prod) LIKE '%base%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Correctores' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%corrector%' OR LOWER(p.descripcion_prod) LIKE '%corrector%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Polvos' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE (LOWER(p.nombre_prod) LIKE '%polvo%' OR LOWER(p.descripcion_prod) LIKE '%polvo%')
  AND LOWER(p.nombre_prod) NOT LIKE '%rubor%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Rubores' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%rubor%' OR LOWER(p.descripcion_prod) LIKE '%rubor%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Iluminadores' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%iluminador%' OR LOWER(p.descripcion_prod) LIKE '%iluminador%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Rostro - Contornos' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%contorno%' OR LOWER(p.descripcion_prod) LIKE '%contorno%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Ojos - Pestañinas' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%máscara%' OR LOWER(p.nombre_prod) LIKE '%mascara%' OR LOWER(p.descripcion_prod) LIKE '%pestañina%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Ojos - Sombras' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%sombra%' OR LOWER(p.nombre_prod) LIKE '%paleta de sombras%' OR LOWER(p.descripcion_prod) LIKE '%sombras%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Ojos - Delineadores' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%delineador%' OR LOWER(p.descripcion_prod) LIKE '%delineador%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Ojos - Cejas' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%cejas%' OR LOWER(p.descripcion_prod) LIKE '%cejas%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Labios - Labiales' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%labial%' OR LOWER(p.descripcion_prod) LIKE '%labial%';

UPDATE producto p JOIN subcategoria s ON s.nombre_subcategoria='Labios - Gloss' AND s.categoria_id_categoria=2
SET p.subcategoria_id_subcategoria=s.id_subcategoria
WHERE LOWER(p.nombre_prod) LIKE '%gloss%' OR LOWER(p.descripcion_prod) LIKE '%gloss%';

-- No se inventan productos para Labios - Delineadores. La subcategoría queda
-- disponible para futuros productos que se creen desde el administrador.
