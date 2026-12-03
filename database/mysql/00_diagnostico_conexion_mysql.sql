-- VETERINARIA HUELLITAS | PASO 00 | DIAGNOSTICO PARA MYSQL WORKBENCH
-- Este archivo SOLO consulta informacion. No modifica tablas ni datos.
-- Conectese primero a su servidor local de MySQL en Workbench.

SELECT
    VERSION() AS version_mysql,
    @@hostname AS nombre_servidor,
    @@port AS puerto_mysql,
    USER() AS usuario_conectado,
    CURRENT_USER() AS cuenta_mysql_autenticada,
    DATABASE() AS base_seleccionada;

SELECT schema_name AS base_datos,
       default_character_set_name AS codificacion
FROM information_schema.schemata
WHERE schema_name = 'veterinaria_huellitas_avance2_entrega_final';

SELECT table_name AS tabla_existente
FROM information_schema.tables
WHERE table_schema = 'veterinaria_huellitas_avance2_entrega_final'
  AND table_type = 'BASE TABLE'
ORDER BY table_name;

-- Si la lista de bases/tabla esta vacia, el paso 01 creara las tablas que falten.
-- Si el acceso a MySQL falla aqui, revise la conexion de Workbench antes de continuar.
