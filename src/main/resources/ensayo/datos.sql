INSERT INTO roles (nombre) VALUES ('Administrador'), ('Recepcionista'), ('Veterinario');
INSERT INTO categorias (nombre) VALUES ('Atención médica'), ('Prevención'), ('Higiene y estética');

INSERT INTO servicios (nombre, descripcion, precio, activo, categoria_id)
SELECT s.nombre, s.descripcion, s.precio, TRUE, c.id
FROM (VALUES
 ('Consulta veterinaria', 'Examen clínico general y orientación para el cuidado de la mascota.', 15000.00, 'Atención médica'),
 ('Vacunación', 'Revisión del esquema de vacunas según edad y antecedentes.', 18000.00, 'Prevención'),
 ('Baño y cuidado', 'Baño y secado adecuados para el tipo de pelaje.', 14000.00, 'Higiene y estética'),
 ('Peluquería', 'Corte y arreglo del pelaje.', 16000.00, 'Higiene y estética'),
 ('Limpieza dental', 'Valoración oral y limpieza según indicación veterinaria.', 32000.00, 'Prevención'),
 ('Emergencias', 'Valoración inicial según disponibilidad.', 25000.00, 'Atención médica')
) s(nombre, descripcion, precio, categoria) JOIN categorias c ON c.nombre = s.categoria;

INSERT INTO propietarios (nombre, cedula, telefono, correo)
VALUES ('Ana Mora', 'DEMO-100', '88880001', 'ana@example.com');
INSERT INTO mascotas (nombre, tipo, raza, edad, id_propietario)
SELECT 'Luna', 'Gato', 'Mestiza', 3, id_propietario FROM propietarios WHERE cedula = 'DEMO-100';
