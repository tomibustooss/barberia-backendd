-- Especialidades
INSERT IGNORE INTO especialidad (id, nombre) VALUES
(1, 'Cortes modernos'),
(2, 'Barba y perfilado'),
(3, 'Estilos clásicos');

-- Barberos de demo (contraseñas en texto plano para esta demo)
INSERT IGNORE INTO barbero (id, nombre, run, correo, password, rol, especialidad_id) VALUES
(1, 'Miguel Ortega',  '11111111-1', 'miguel@barberia.cl',  'barbero123', 'BARBERO', 1),
(2, 'Lucas Rojas',    '22222222-2', 'lucas@barberia.cl',   'barbero123', 'BARBERO', 2),
(3, 'Diego Álvarez',  '33333333-3', 'diego@barberia.cl',   'barbero123', 'BARBERO', 3);
