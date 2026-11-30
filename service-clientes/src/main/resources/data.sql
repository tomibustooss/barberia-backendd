-- Tipos de cliente
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (1, 'Regular');
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (2, 'VIP');
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (3, 'Premium');

-- Clientes de demo
-- admin@barberia.cl   / admin123   -> rol ADMIN
-- cliente@barberia.cl / cliente123 -> rol CLIENTE
-- Las claves van con hash BCrypt (verificado). Se usa ON DUPLICATE KEY UPDATE para que,
-- si la base ya tenia estos usuarios con el hash antiguo (que no correspondia a la clave),
-- se corrija al volver a levantar el servicio.
INSERT INTO cliente (id, run, nombres, apellidos, correo, telefono, password, rol, tipo_cliente_id)
VALUES
(1, '12345678-9', 'Admin', 'Sistema',  'admin@barberia.cl',   '+56912345678',
 '$2a$10$RTwXkqT7YYk2uyssyxYgh.Ot0HAsXkzdzYOqYn/iT47eXWPrRd0/m', 'ADMIN',   1),
(2, '98765432-1', 'Ana',   'Garcia',   'cliente@barberia.cl', '+56987654321',
 '$2a$10$x.26Vdens7luDeOvI5mkxumqmbb9pcEsL1fNsnLdAd9vS7.5d3BM2', 'CLIENTE', 1)
ON DUPLICATE KEY UPDATE password = VALUES(password), rol = VALUES(rol);
