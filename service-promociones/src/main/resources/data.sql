-- Promociones de demo
INSERT IGNORE INTO promocion (id, codigo, descripcion, descuento_porcentaje, fecha_inicio, fecha_fin) VALUES
(1, 'COMBO20',   'Combo corte + barba: válido en todas las sucursales.',    20.0, '2026-11-01', '2026-12-31'),
(2, 'LUNES15',   'Lunes barbero: descuento para reservas hechas en lunes.', 15.0, '2026-11-01', '2026-12-31'),
(3, 'BIENVENIDO10', 'Primera visita: promoción para clientes nuevos.',      10.0, '2026-11-01', '2027-03-31');
