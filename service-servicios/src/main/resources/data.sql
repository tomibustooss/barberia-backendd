-- Servicios de demo para Barbería Norte
INSERT IGNORE INTO servicio (id, nombre, duracion_minutos, precio, categoria, descripcion, imagen, popular) VALUES
(1, 'Corte clásico',      40, 18000.0, 'Cabello', 'Corte moderno con precisión y estilo clásico para cualquier tipo de cabello.',
 'https://images.unsplash.com/photo-1517832606299-7ae9b720a186?auto=format&fit=crop&w=900&q=80', true),
(2, 'Corte + barba',      60, 26000.0, 'Combo',   'Servicio completo para mantener cabello y barba con un look cuidado y profesional.',
 'https://images.unsplash.com/photo-1621605815971-fbc98d665033?auto=format&fit=crop&w=900&q=80', true),
(3, 'Perfilado de barba', 30, 12000.0, 'Barba',   'Perfilado, delineado y cuidado para una barba impecable en cada visita.',
 'https://images.unsplash.com/photo-1503951914875-452162b0f3f1?auto=format&fit=crop&w=900&q=80', false),
(4, 'Afeitado premium',   35, 15000.0, 'Facial',  'Afeitado con toalla caliente, productos premium y atención personalizada.',
 'https://images.unsplash.com/photo-1521590832167-7bcbfaa6381f?auto=format&fit=crop&w=900&q=80', false);
