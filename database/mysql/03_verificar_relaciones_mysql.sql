-- VETERINARIA HUELLITAS | PASO 03 | VERIFICACION PARA MYSQL WORKBENCH
-- Solo lectura; no altera registros ni tablas.
USE `veterinaria_huellitas_avance2_entrega_final`;

SELECT DATABASE() AS base_datos, VERSION() AS version_mysql;

SELECT table_name AS tabla
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
ORDER BY table_name;

SELECT kcu.constraint_name AS clave_foranea,
       kcu.table_name AS tabla_origen,
       kcu.column_name AS columna_origen,
       kcu.referenced_table_name AS tabla_destino,
       kcu.referenced_column_name AS columna_destino
FROM information_schema.key_column_usage AS kcu
WHERE kcu.table_schema = DATABASE()
  AND kcu.referenced_table_name IS NOT NULL
ORDER BY kcu.table_name, kcu.constraint_name;

-- Ejercicio de categorias de servicios (Guia 4).
SELECT s.id_servicio AS IdServicio,
       s.nombre AS Servicio,
       s.precio AS PrecioCRC,
       s.activo AS Activo,
       c.nombre AS Categoria
FROM `servicios` s
LEFT JOIN `categorias` c ON c.id = s.categoria_id
ORDER BY c.nombre, s.nombre;

-- Servicios de la base anterior que aun no tienen una categoria asignada.
SELECT id_servicio AS IdServicio, nombre AS Servicio
FROM `servicios`
WHERE categoria_id IS NULL
ORDER BY nombre;

-- Cantidades para capturas de evidencias del Avance 3.
SELECT 'roles' AS tabla, COUNT(*) AS registros FROM `roles`
UNION ALL SELECT 'usuarios', COUNT(*) FROM `usuarios`
UNION ALL SELECT 'propietarios', COUNT(*) FROM `propietarios`
UNION ALL SELECT 'mascotas', COUNT(*) FROM `mascotas`
UNION ALL SELECT 'categorias', COUNT(*) FROM `categorias`
UNION ALL SELECT 'servicios', COUNT(*) FROM `servicios`
UNION ALL SELECT 'citas', COUNT(*) FROM `citas`
UNION ALL SELECT 'consultas_contacto', COUNT(*) FROM `consultas_contacto`;
