-- VETERINARIA HUELLITAS | PASO 02 | DATOS DE PRUEBA PARA MYSQL
-- Conversion de 02_datos_demo.sql (SQL Server) a MySQL Workbench.
-- Se pueden ejecutar varias veces sin duplicar los ejemplos indicados.
-- No cambia precios, descripciones ni datos de personas/mascotas/usuarios existentes.
-- Solo completa categoria_id donde este vacio para los nombres que coinciden.
-- Los precios son EJEMPLOS ACADEMICOS en colones (CRC), no tarifas reales.

USE `veterinaria_huellitas_avance2_entrega_final`;
START TRANSACTION;

INSERT INTO `categorias` (`nombre`)
SELECT 'Atención médica' WHERE NOT EXISTS
  (SELECT 1 FROM `categorias` WHERE `nombre` = 'Atención médica');
INSERT INTO `categorias` (`nombre`)
SELECT 'Prevención' WHERE NOT EXISTS
  (SELECT 1 FROM `categorias` WHERE `nombre` = 'Prevención');
INSERT INTO `categorias` (`nombre`)
SELECT 'Higiene y estética' WHERE NOT EXISTS
  (SELECT 1 FROM `categorias` WHERE `nombre` = 'Higiene y estética');

-- Servicios del archivo original de SQL Server: inserta los que falten.
-- Conserva los precios de servicios que ya existen.
INSERT INTO `servicios` (`nombre`, `descripcion`, `precio`, `activo`, `categoria_id`)
SELECT d.nombre, d.descripcion, d.precio, 1, c.id
FROM (
  SELECT 'Consulta veterinaria' AS nombre,
         'Examen clínico general y orientación para el cuidado de la mascota.' AS descripcion,
         15000.00 AS precio, 'Atención médica' AS categoria
  UNION ALL SELECT 'Vacunación', 'Revisión del esquema de vacunas según edad y antecedentes.', 18000.00, 'Prevención'
  UNION ALL SELECT 'Baño y cuidado', 'Baño y secado adecuados para el tipo de pelaje.', 14000.00, 'Higiene y estética'
  UNION ALL SELECT 'Peluquería', 'Corte y arreglo de pelaje según las necesidades de la mascota.', 16000.00, 'Higiene y estética'
  UNION ALL SELECT 'Limpieza dental', 'Valoración de la salud oral y limpieza según indicación veterinaria.', 32000.00, 'Prevención'
  UNION ALL SELECT 'Emergencias', 'Valoración inicial de situaciones urgentes según disponibilidad.', 25000.00, 'Atención médica'
) AS d
JOIN `categorias` c ON c.nombre = d.categoria
WHERE NOT EXISTS (SELECT 1 FROM `servicios` s WHERE s.nombre = d.nombre);

-- Si un servicio del mismo nombre existia desde el Avance 2 (por ejemplo,
-- Vacunacion), completar SOLO su categoria vacia; NO cambiar su precio.
UPDATE `servicios` AS s
JOIN (
  SELECT 'Consulta veterinaria' AS nombre, 'Atención médica' AS categoria
  UNION ALL SELECT 'Vacunación', 'Prevención'
  UNION ALL SELECT 'Baño y cuidado', 'Higiene y estética'
  UNION ALL SELECT 'Peluquería', 'Higiene y estética'
  UNION ALL SELECT 'Limpieza dental', 'Prevención'
  UNION ALL SELECT 'Emergencias', 'Atención médica'
) AS d ON d.nombre = s.nombre
JOIN `categorias` AS c ON c.nombre = d.categoria
SET s.categoria_id = c.id
WHERE s.categoria_id IS NULL;

-- Si ya existe DEMO-100, se respeta totalmente ese propietario.
SET @nuevo_propietario_demo = (
  SELECT IF(COUNT(*) = 0, 1, 0)
  FROM `propietarios` WHERE `cedula` = 'DEMO-100'
);

INSERT INTO `propietarios` (`nombre`, `cedula`, `correo`)
SELECT 'Ana Mora', 'DEMO-100', 'ana.mora.huellitas@example.com'
WHERE @nuevo_propietario_demo = 1;

-- Solo crea a Luna cuando tambien se acaba de insertar DEMO-100,
-- igual que en el script original de SQL Server.
INSERT INTO `mascotas` (`nombre`, `tipo`, `raza`, `edad`, `id_propietario`)
SELECT 'Luna', 'Gato', 'Mestiza', 3, p.id_propietario
FROM `propietarios` p
WHERE p.cedula = 'DEMO-100' AND @nuevo_propietario_demo = 1;

COMMIT;

SELECT 'categorias' AS tabla, COUNT(*) AS registros FROM `categorias`
UNION ALL SELECT 'servicios', COUNT(*) FROM `servicios`
UNION ALL SELECT 'propietarios', COUNT(*) FROM `propietarios`
UNION ALL SELECT 'mascotas', COUNT(*) FROM `mascotas`;

-- Este script NO crea contraseñas ni reactiva cuentas. El login de la
-- aplicación necesita cuentas con hashes BCrypt configuradas por separado.
