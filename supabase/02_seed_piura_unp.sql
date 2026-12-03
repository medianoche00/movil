-- ============================================================================
-- EMPRENDEPIURA - SCRIPT 02 (UNIFICADO): DATOS DE PRUEBA (PIURA + UNP)
-- ============================================================================
-- Ejecutar en Supabase -> SQL Editor DESPUES del Script 01.
--
-- Contrasena para todas las cuentas de prueba: 123456
-- Hash compatible con HashUtil.kt: SHA-256('UNP_MARKET_2026:' || password)
--
-- Cuentas incluidas (7 en total):
--   1 Administrador (solo rol ADMIN, sin emprendimiento):
--     - DNI 00000001 -> Administrador EmprendePiura
--
--   3 Emprendedores con 3 Emprendimientos aprobados (9 productos activos):
--     - DNI 00000002 -> Valeria Mendoza  | Dulces & Snacks UNP
--     - DNI 00000003 -> Carlos Chunga    | Norte Artesanal Piura
--     - DNI 00000004 -> Diego Palacios   | Tech & Apuntes UNP
--
--   3 Compradores (limpios, listos para comprar, chatear o solicitar tienda):
--     - DNI 00000005 -> Marco Garcia
--     - DNI 00000006 -> Lucia Flores
--     - DNI 00000007 -> Sebastian Rojas
-- ============================================================================

-- 1. CATEGORIAS ORIENTADAS A PIURA Y COMUNIDAD UNIVERSITARIA
INSERT INTO public.categorias (id, nombre, icono, orden, activa)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'Alimentos y Postres', 'fastfood',  1, TRUE),
    ('11111111-1111-1111-1111-111111111102', 'Apuntes y Papelería', 'menu_book', 2, TRUE),
    ('11111111-1111-1111-1111-111111111103', 'Moda y Accesorios',   'checkroom', 3, TRUE),
    ('11111111-1111-1111-1111-111111111104', 'Tecnología',          'devices',   4, TRUE),
    ('11111111-1111-1111-1111-111111111105', 'Artesanía Piurana',   'palette',   5, TRUE),
    ('11111111-1111-1111-1111-111111111106', 'Servicios UNP',       'build',     6, TRUE)
ON CONFLICT (nombre) DO NOTHING;

-- 2. USUARIOS DE PRUEBA (1 ADMIN + 3 EMPRENDEDORES + 3 COMPRADORES)
INSERT INTO public.usuarios (id, dni, nombre, correo, telefono, password_hash, rol, zona_piura)
VALUES
    -- Administrador (papel exclusivo ADMIN)
    (
        '22222222-2222-2222-2222-222222222201',
        '00000001',
        'Administrador EmprendePiura',
        'admin@unpmarket.pe',
        '969000001',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'ADMIN',
        'Campus UNP'
    ),
    -- Emprendedor 1
    (
        '22222222-2222-2222-2222-222222222202',
        '00000002',
        'Valeria Mendoza',
        'valeria.dulces@unpmarket.pe',
        '969111222',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Campus UNP'
    ),
    -- Emprendedor 2
    (
        '22222222-2222-2222-2222-222222222203',
        '00000003',
        'Carlos Chunga',
        'carlos.artesanal@unpmarket.pe',
        '969222333',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Piura Centro'
    ),
    -- Emprendedor 3
    (
        '22222222-2222-2222-2222-222222222204',
        '00000004',
        'Diego Palacios',
        'diego.tech@unpmarket.pe',
        '969333444',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Castilla'
    ),
    -- Comprador 1
    (
        '22222222-2222-2222-2222-222222222205',
        '00000005',
        'Marco Garcia',
        'marco.comprador@unpmarket.pe',
        '969444555',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Castilla'
    ),
    -- Comprador 2
    (
        '22222222-2222-2222-2222-222222222206',
        '00000006',
        'Lucía Flores',
        'lucia.compradora@unpmarket.pe',
        '969555666',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Piura Centro'
    ),
    -- Comprador 3
    (
        '22222222-2222-2222-2222-222222222207',
        '00000007',
        'Sebastián Rojas',
        'sebastian.comprador@unpmarket.pe',
        '969666777',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Campus UNP'
    )
ON CONFLICT (dni) DO UPDATE
SET nombre   = EXCLUDED.nombre,
    correo   = EXCLUDED.correo,
    telefono = EXCLUDED.telefono,
    rol      = EXCLUDED.rol,
    zona_piura = EXCLUDED.zona_piura,
    activo   = TRUE;

-- 3. TRES EMPRENDIMIENTOS APROBADOS
INSERT INTO public.emprendimientos (
    id, usuario_id, nombre_tienda, descripcion, categoria_principal,
    zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin, estado
)
VALUES
    (
        '33333333-3333-3333-3333-333333333301',
        '22222222-2222-2222-2222-222222222202',
        'Dulces & Snacks UNP',
        'Postres artesanales, chocotejas piuranas, natillas y chifles recién hechos para estudiantes de la UNP.',
        'Alimentos y Postres',
        'Campus UNP',
        'Explanada / Comedor UNP',
        '969111222',
        '969111222',
        'APROBADO'
    ),
    (
        '33333333-3333-3333-3333-333333333302',
        '22222222-2222-2222-2222-222222222203',
        'Norte Artesanal Piura',
        'Sombreros de paja toquilla de Catacaos, polos algodón pima y accesorios norteños con entrega en Piura y UNP.',
        'Artesanía Piurana',
        'Piura Centro',
        'Plaza de Armas de Piura',
        '969222333',
        '969222333',
        'APROBADO'
    ),
    (
        '33333333-3333-3333-3333-333333333303',
        '22222222-2222-2222-2222-222222222204',
        'Tech & Apuntes UNP',
        'Accesorios para laptops, kits de apuntes universitarios y mantenimiento preventivo para estudiantes de Piura.',
        'Tecnología',
        'Castilla',
        'Puerta Principal UNP',
        '969333444',
        '969333444',
        'APROBADO'
    )
ON CONFLICT (usuario_id) DO UPDATE
SET nombre_tienda            = EXCLUDED.nombre_tienda,
    descripcion              = EXCLUDED.descripcion,
    categoria_principal      = EXCLUDED.categoria_principal,
    zona_piura               = EXCLUDED.zona_piura,
    punto_encuentro_habitual = EXCLUDED.punto_encuentro_habitual,
    telefono_contacto        = EXCLUDED.telefono_contacto,
    numero_yape_plin         = EXCLUDED.numero_yape_plin,
    estado                   = EXCLUDED.estado;

-- 4. CATALOGO INICIAL (9 PRODUCTOS ACTIVOS: 3 POR CADA EMPRENDIMIENTO)
INSERT INTO public.productos (
    id, emprendimiento_id, categoria_id, titulo, descripcion, precio, stock, imagen_url, zona_piura, estado, destacado
)
VALUES
    -- Tienda 1: Dulces & Snacks UNP
    (
        '44444444-4444-4444-4444-444444444401',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Caja x6 Chocotejas de Algarrobina y Pecana',
        'Elaboración casera piurana. Entrega entre clases en la Explanada o Facultad de Ingeniería.',
        15.00, 15,
        'https://live.staticflickr.com/7344/9104043188_0fb018b7ab_b.jpg',
        'Campus UNP', 'ACTIVO', TRUE
    ),
    (
        '44444444-4444-4444-4444-444444444402',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Chifles Piuranos Crocantes + Cancha (250g)',
        'Plátano bellaco frito al día con sal de Sechura. Bolsa sellada ideal para media tarde.',
        8.50, 25,
        'https://live.staticflickr.com/5218/5421745396_f40eb5d281.jpg',
        'Campus UNP', 'ACTIVO', FALSE
    ),
    (
        '44444444-4444-4444-4444-444444444403',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Natilla Piurana Tradicional 500g',
        'Envase hermético de vidrio. Pedidos para recoger en Puerta Principal UNP o Castilla.',
        18.00, 10,
        'https://live.staticflickr.com/3069/2985397478_c80f527163_b.jpg',
        'Castilla', 'ACTIVO', TRUE
    ),

    -- Tienda 2: Norte Artesanal Piura
    (
        '44444444-4444-4444-4444-444444444404',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Sombrero de Paja Toquilla Catacaos',
        'Tejido fino artesanal ideal para el sol piurano y salidas de campo universitarias.',
        45.00, 8,
        'https://live.staticflickr.com/3076/2808288019_5ee510b51d_b.jpg',
        'Piura Centro', 'ACTIVO', TRUE
    ),
    (
        '44444444-4444-4444-4444-444444444405',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111103',
        'Polo Algodón Pima Piura (Unisex S-M-L)',
        'Algodón pima 100% fresco para clima cálido, con bordado discreto norteño.',
        36.00, 14,
        'https://live.staticflickr.com/3641/3474684226_296a8d320a.jpg',
        'Piura Centro', 'ACTIVO', FALSE
    ),
    (
        '44444444-4444-4444-4444-444444444406',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Bolso Tejido Artesanal de Fibra Natural',
        'Hecho a mano por artesanos de Catacaos, resistente y liviano para cuadernos y uso diario.',
        28.00, 10,
        'https://live.staticflickr.com/1741/40776081110_e606152404_b.jpg',
        'Catacaos', 'ACTIVO', FALSE
    ),

    -- Tienda 3: Tech & Apuntes UNP
    (
        '44444444-4444-4444-4444-444444444407',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111102',
        'Kit Apuntes + Cuaderno Anillado Ingeniería',
        'Pack universitario con cuaderno cuadriculado A4 pasta dura, separadores y resaltadores pastel.',
        22.00, 12,
        'https://live.staticflickr.com/4099/4827013488_60953318d3_b.jpg',
        'Campus UNP', 'ACTIVO', FALSE
    ),
    (
        '44444444-4444-4444-4444-444444444408',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111104',
        'Soporte Plegable de Aluminio para Laptop',
        'Base ergonómica regulable con funda de transporte, compatible con laptops de 13 a 17 pulgadas.',
        34.00, 9,
        'https://live.staticflickr.com/7245/7186476574_1c25deb36d_b.jpg',
        'Castilla', 'ACTIVO', TRUE
    ),
    (
        '44444444-4444-4444-4444-444444444409',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111106',
        'Mantenimiento Preventivo + Pasta Térmica Laptop',
        'Limpieza interna completa, cambio de pasta térmica y optimización del sistema en el mismo día.',
        40.00, 6,
        'https://live.staticflickr.com/2525/3820393243_92ba7ef67e_b.jpg',
        'Castilla', 'ACTIVO', FALSE
    )
ON CONFLICT (id) DO UPDATE
SET imagen_url = EXCLUDED.imagen_url;
