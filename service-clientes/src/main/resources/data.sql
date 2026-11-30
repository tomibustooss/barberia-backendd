-- Tipos de cliente
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (1, 'Regular');
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (2, 'VIP');
INSERT IGNORE INTO tipo_cliente (id, nombre) VALUES (3, 'Premium');

-- Clientes de demo
-- INSERT IGNORE conserva intactos los usuarios existentes al reiniciar el servicio.
INSERT IGNORE INTO cliente (id, run, nombres, apellidos, correo, telefono, password, rol, tipo_cliente_id)
VALUES
(1, '12345678-9', 'Admin', 'Sistema',  'admin@barberia.cl',   '+56912345678',
 '$2a$10$RTwXkqT7YYk2uyssyxYgh.Ot0HAsXkzdzYOqYn/iT47eXWPrRd0/m', 'ADMIN',   1),
(2, '98765432-1', 'Ana',   'Garcia',   'cliente@barberia.cl', '+56987654321',
 '$2a$10$x.26Vdens7luDeOvI5mkxumqmbb9pcEsL1fNsnLdAd9vS7.5d3BM2', 'CLIENTE', 1);
