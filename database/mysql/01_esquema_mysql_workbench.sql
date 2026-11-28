-- VETERINARIA HUELLITAS | PASO 01 | ESQUEMA MYSQL 8
-- Conversion del archivo 01_esquema_sql_server.sql suministrado.
-- Conserva la base historica del Avance 2 y incorpora categorias como octava tabla.
-- SEGURIDAD: NO contiene DROP TABLE, DROP DATABASE ni DELETE.
-- ANTES DE USAR EN UNA BASE CON DATOS: genere una copia de seguridad en Workbench.
-- Este script se puede repetir. CREATE TABLE IF NOT EXISTS NO modifica tablas existentes.

CREATE DATABASE IF NOT EXISTS `veterinaria_huellitas_avance2_entrega_final`
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `veterinaria_huellitas_avance2_entrega_final`;

CREATE TABLE IF NOT EXISTS `roles` (
  `id_rol` INT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`id_rol`),
  UNIQUE KEY `uq_rol_nombre` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `propietarios` (
  `id_propietario` INT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(100) NOT NULL,
  `cedula` VARCHAR(30) NOT NULL,
  `telefono` VARCHAR(20) DEFAULT NULL,
  `correo` VARCHAR(100) DEFAULT NULL,
  `fecha_registro` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_propietario`),
  UNIQUE KEY `uq_propietarios_cedula` (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `categorias` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_categorias_nombre` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `usuarios` (
  `id_usuario` INT NOT NULL AUTO_INCREMENT,
  `nombre_completo` VARCHAR(100) NOT NULL,
  `usuario` VARCHAR(50) NOT NULL,
  `correo` VARCHAR(120) DEFAULT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `id_rol` INT NOT NULL,
  `activo` TINYINT(1) NOT NULL DEFAULT 1,
  `fecha_registro` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_usuario`),
  UNIQUE KEY `uq_usuarios_usuario` (`usuario`),
  UNIQUE KEY `uq_usuarios_correo` (`correo`),
  KEY `idx_usuarios_rol` (`id_rol`),
  CONSTRAINT `fk_usuarios_roles` FOREIGN KEY (`id_rol`) REFERENCES `roles` (`id_rol`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `mascotas` (
  `id_mascota` INT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(100) NOT NULL,
  `tipo` VARCHAR(50) NOT NULL,
  `raza` VARCHAR(100) DEFAULT NULL,
  `edad` INT DEFAULT NULL,
  `observaciones` TEXT,
  `id_propietario` INT NOT NULL,
  `fecha_registro` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_mascota`),
  KEY `idx_mascotas_propietario` (`id_propietario`),
  CONSTRAINT `fk_mascotas_propietarios` FOREIGN KEY (`id_propietario`)
    REFERENCES `propietarios` (`id_propietario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `servicios` (
  `id_servicio` INT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(100) NOT NULL,
  `descripcion` TEXT,
  `precio` DECIMAL(12,2) DEFAULT NULL,
  `activo` TINYINT(1) DEFAULT 1,
  `categoria_id` BIGINT DEFAULT NULL,
  PRIMARY KEY (`id_servicio`),
  KEY `idx_servicios_categoria` (`categoria_id`),
  CONSTRAINT `fk_servicios_categorias` FOREIGN KEY (`categoria_id`)
    REFERENCES `categorias` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- MIGRACION NO DESTRUCTIVA: la tabla servicios del Avance 2 tenia solo 5 campos.
-- Agregar categoria_id SOLO si no existe (MySQL no admite de forma universal
-- ALTER TABLE ADD COLUMN IF NOT EXISTS; por eso se usa SQL preparado).
SET @sql_agregar_columna = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE `servicios` ADD COLUMN `categoria_id` BIGINT NULL',
            'SELECT ''categoria_id ya existe; sin cambios'' AS aviso')
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'servicios'
    AND column_name = 'categoria_id'
);
PREPARE agregar_columna FROM @sql_agregar_columna;
EXECUTE agregar_columna;
DEALLOCATE PREPARE agregar_columna;

-- Asociar la nueva columna a categorias, sin duplicar una llave foranea existente.
SET @sql_agregar_fk = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE `servicios` ADD CONSTRAINT `fk_servicios_categorias` FOREIGN KEY (`categoria_id`) REFERENCES `categorias` (`id`)',
            'SELECT ''Relacion servicios-categorias ya existe; sin cambios'' AS aviso')
  FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE()
    AND table_name = 'servicios'
    AND column_name = 'categoria_id'
    AND referenced_table_name = 'categorias'
    AND referenced_column_name = 'id'
);
PREPARE agregar_fk FROM @sql_agregar_fk;
EXECUTE agregar_fk;
DEALLOCATE PREPARE agregar_fk;

CREATE TABLE IF NOT EXISTS `citas` (
  `id_cita` INT NOT NULL AUTO_INCREMENT,
  `id_mascota` INT NOT NULL,
  `id_servicio` INT NOT NULL,
  `id_veterinario` INT DEFAULT NULL,
  `fecha` DATE NOT NULL,
  `hora` TIME NOT NULL,
  `duracion_minutos` SMALLINT UNSIGNED NOT NULL DEFAULT 30,
  `motivo_consulta` VARCHAR(255) DEFAULT NULL,
  `estado` VARCHAR(30) DEFAULT 'Pendiente',
  `observaciones` TEXT,
  `fecha_registro` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_cita`),
  KEY `idx_citas_mascota` (`id_mascota`),
  KEY `idx_citas_servicio` (`id_servicio`),
  KEY `idx_citas_veterinario_estado` (`id_veterinario`, `estado`),
  CONSTRAINT `fk_citas_mascotas` FOREIGN KEY (`id_mascota`) REFERENCES `mascotas` (`id_mascota`),
  CONSTRAINT `fk_citas_servicios` FOREIGN KEY (`id_servicio`) REFERENCES `servicios` (`id_servicio`),
  CONSTRAINT `fk_citas_veterinarios` FOREIGN KEY (`id_veterinario`) REFERENCES `usuarios` (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `consultas_contacto` (
  `id_consulta` INT NOT NULL AUTO_INCREMENT,
  `nombre` VARCHAR(100) NOT NULL,
  `correo` VARCHAR(100) NOT NULL,
  `telefono` VARCHAR(20) DEFAULT NULL,
  `motivo` VARCHAR(100) DEFAULT NULL,
  `mensaje` TEXT NOT NULL,
  `fecha_envio` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_consulta`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Mantener roles previos: insertar solamente cuando no existan.
INSERT INTO `roles` (`nombre`)
SELECT 'Administrador' WHERE NOT EXISTS (SELECT 1 FROM `roles` WHERE `nombre` = 'Administrador');
INSERT INTO `roles` (`nombre`)
SELECT 'Recepcionista' WHERE NOT EXISTS (SELECT 1 FROM `roles` WHERE `nombre` = 'Recepcionista');
INSERT INTO `roles` (`nombre`)
SELECT 'Veterinario' WHERE NOT EXISTS (SELECT 1 FROM `roles` WHERE `nombre` = 'Veterinario');

SELECT DATABASE() AS base_actual;
SHOW TABLES;
