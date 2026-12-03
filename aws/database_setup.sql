-- ============================================================================
-- EMPRENDEPIURA - SCRIPT UNIFICADO PARA AMAZON RDS (POSTGRESQL)
-- Archivo: aws/database_setup.sql
-- ============================================================================
-- Compatible con Amazon RDS PostgreSQL (v14, v15, v16, v17) y PostgreSQL local.
-- Sin dependencias de Supabase (sin supabase_realtime, sin RLS, sin storage.*).
-- El control de acceso y la carga de archivos se gestionan desde el backend
-- (Kotlin/Ktor en EC2) + Amazon S3.
--
-- Incluye:
--   1. Extension pgcrypto y limpieza previa para ejecucion idempotente.
--   2. Esquema completo: usuarios, emprendimientos, categorias, productos,
--      ordenes, orden_items, conversaciones y mensajes.
--   3. Triggers de negocio (sincronizacion de rol, bloqueo de chat, cabecera).
--   4. Funciones transaccionales (crear_orden_con_stock, actualizar_estado_orden).
--   5. Datos realistas de Piura y la Universidad Nacional de Piura (UNP):
--        - 6 categorias
--        - 16 usuarios (2 admins, 8 emprendedores, 6 compradores)
--        - 8 emprendimientos (6 aprobados, 1 pendiente, 1 suspendido)
--        - 24 productos (4 por cada emprendimiento aprobado)
--        - 6 ordenes en todos los estados (PENDIENTE, CONFIRMADO, EN_CAMINO,
--          ENTREGADO, CANCELADO) con sus orden_items
--        - 4 conversaciones de chat con historial realista de mensajes
--
-- Contrasena para todas las cuentas de prueba: 123456
-- Hash compatible con HashUtil.kt: SHA-256('UNP_MARKET_2026:' || password)
--
-- Cuentas rapidas para pruebas:
--   ADMIN:       DNI 70451289 (Rodrigo Alzamora Seminario)
--   EMPRENDEDOR: DNI 72841950 (Valeria Mendoza - Dulces & Snacks UNP)
--   EMPRENDEDOR: DNI 73918422 (Diego Palacios  - Tech & Apuntes UNP)
--   COMPRADOR:   DNI 74829103 (Marco Antonio Garcia Morales)
-- ============================================================================

SET client_encoding = 'UTF8';

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ----------------------------------------------------------------------------
-- 0. LIMPIEZA TOTAL PARA REINICIAR BASE DE DATOS EN LIMPIO
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS public.mensajes        CASCADE;
DROP TABLE IF EXISTS public.conversaciones  CASCADE;
DROP TABLE IF EXISTS public.orden_items     CASCADE;
DROP TABLE IF EXISTS public.ordenes         CASCADE;
DROP TABLE IF EXISTS public.productos       CASCADE;
DROP TABLE IF EXISTS public.categorias      CASCADE;
DROP TABLE IF EXISTS public.emprendimientos CASCADE;
DROP TABLE IF EXISTS public.usuarios        CASCADE;

DROP FUNCTION IF EXISTS public.crear_orden_con_stock(UUID, UUID, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, JSONB);
DROP FUNCTION IF EXISTS public.actualizar_estado_orden(UUID, TEXT);
DROP FUNCTION IF EXISTS public.actualizar_estado_orden(UUID, TEXT, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.sync_rol_al_aprobar_emprendimiento();
DROP FUNCTION IF EXISTS public.validar_bloqueo_antes_de_mensaje();
DROP FUNCTION IF EXISTS public.actualizar_cabecera_conversacion();

-- ----------------------------------------------------------------------------
-- 1. USUARIOS (Huella y rostro opcionales; 3 roles: COMPRADOR, EMPRENDEDOR, ADMIN)
-- ----------------------------------------------------------------------------
CREATE TABLE public.usuarios (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dni             TEXT NOT NULL UNIQUE,
    nombre          TEXT NOT NULL,
    correo          TEXT NOT NULL UNIQUE,
    telefono        TEXT NOT NULL DEFAULT '',
    password_hash   TEXT NOT NULL,
    rol             TEXT NOT NULL DEFAULT 'COMPRADOR'
                        CHECK (rol IN ('COMPRADOR', 'EMPRENDEDOR', 'ADMIN')),
    zona_piura      TEXT NOT NULL DEFAULT 'Campus UNP',
    huella          TEXT NOT NULL DEFAULT '',
    imagen_facial   TEXT NOT NULL DEFAULT '',
    vector_facial   TEXT NOT NULL DEFAULT '',
    avatar_url      TEXT,
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_usuarios_rol ON public.usuarios(rol);

-- ----------------------------------------------------------------------------
-- 2. EMPRENDIMIENTOS (Solicitud y aprobacion gestionada por el Administrador)
-- ----------------------------------------------------------------------------
CREATE TABLE public.emprendimientos (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id                UUID NOT NULL UNIQUE REFERENCES public.usuarios(id) ON DELETE CASCADE,
    nombre_tienda             TEXT NOT NULL,
    descripcion               TEXT NOT NULL DEFAULT '',
    categoria_principal       TEXT NOT NULL DEFAULT 'Alimentos y Postres',
    zona_piura                TEXT NOT NULL DEFAULT 'Campus UNP',
    punto_encuentro_habitual  TEXT NOT NULL DEFAULT 'Puerta Principal UNP',
    telefono_contacto         TEXT NOT NULL,
    numero_yape_plin          TEXT DEFAULT '',
    qr_pago_url               TEXT,
    logo_url                  TEXT,
    estado                    TEXT NOT NULL DEFAULT 'PENDIENTE'
                                  CHECK (estado IN ('PENDIENTE', 'APROBADO', 'SUSPENDIDO')),
    motivo_revision           TEXT DEFAULT '',
    creado_en                 TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    actualizado_en            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_emprendimientos_estado ON public.emprendimientos(estado);

CREATE OR REPLACE FUNCTION public.sync_rol_al_aprobar_emprendimiento()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.actualizado_en := NOW();
    IF NEW.estado = 'APROBADO' THEN
        UPDATE public.usuarios
        SET rol = 'EMPRENDEDOR'
        WHERE id = NEW.usuario_id
          AND rol <> 'ADMIN';
    ELSIF NEW.estado = 'SUSPENDIDO' THEN
        UPDATE public.usuarios
        SET rol = 'COMPRADOR'
        WHERE id = NEW.usuario_id
          AND rol = 'EMPRENDEDOR';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_sync_rol_emprendimiento
BEFORE INSERT OR UPDATE OF estado ON public.emprendimientos
FOR EACH ROW
EXECUTE FUNCTION public.sync_rol_al_aprobar_emprendimiento();

-- ----------------------------------------------------------------------------
-- 3. CATEGORIAS
-- ----------------------------------------------------------------------------
CREATE TABLE public.categorias (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre    TEXT NOT NULL UNIQUE,
    icono     TEXT NOT NULL DEFAULT 'category',
    orden     INT NOT NULL DEFAULT 0,
    activa    BOOLEAN NOT NULL DEFAULT TRUE
);

-- ----------------------------------------------------------------------------
-- 4. PRODUCTOS
-- ----------------------------------------------------------------------------
CREATE TABLE public.productos (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    emprendimiento_id UUID NOT NULL REFERENCES public.emprendimientos(id) ON DELETE CASCADE,
    categoria_id      UUID NOT NULL REFERENCES public.categorias(id) ON DELETE RESTRICT,
    titulo            TEXT NOT NULL,
    descripcion       TEXT NOT NULL DEFAULT '',
    precio            NUMERIC(10, 2) NOT NULL CHECK (precio > 0),
    stock             INT NOT NULL DEFAULT 1 CHECK (stock >= 0),
    zona_piura        TEXT NOT NULL DEFAULT 'Campus UNP',
    imagen_url        TEXT,
    estado            TEXT NOT NULL DEFAULT 'ACTIVO'
                          CHECK (estado IN ('ACTIVO', 'PAUSADO', 'OCULTO_ADMIN')),
    destacado         BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_productos_emprendimiento ON public.productos(emprendimiento_id);
CREATE INDEX idx_productos_categoria      ON public.productos(categoria_id);
CREATE INDEX idx_productos_zona           ON public.productos(zona_piura);
CREATE INDEX idx_productos_estado         ON public.productos(estado);

-- ----------------------------------------------------------------------------
-- 5. ORDENES Y DETALLE (Con fechas exactas de creacion, entrega y cierre)
-- ----------------------------------------------------------------------------
CREATE TABLE public.ordenes (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    codigo_orden       TEXT NOT NULL UNIQUE,
    comprador_id       UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE RESTRICT,
    emprendimiento_id  UUID NOT NULL REFERENCES public.emprendimientos(id) ON DELETE RESTRICT,
    tipo_entrega       TEXT NOT NULL CHECK (tipo_entrega IN ('PUNTO_ENCUENTRO', 'DELIVERY')),
    direccion_o_punto  TEXT NOT NULL,
    metodo_pago        TEXT NOT NULL CHECK (metodo_pago IN ('CONTRA_ENTREGA', 'YAPE_PLIN')),
    comprobante_url    TEXT,
    codigo_operacion   TEXT DEFAULT '',
    total              NUMERIC(10, 2) NOT NULL CHECK (total >= 0),
    estado             TEXT NOT NULL DEFAULT 'PENDIENTE'
                           CHECK (estado IN ('PENDIENTE', 'CONFIRMADO', 'EN_CAMINO', 'ENTREGADO', 'CANCELADO')),
    notas_comprador    TEXT NOT NULL DEFAULT '',
    motivo_cierre      TEXT NOT NULL DEFAULT '',
    resuelto_por       TEXT NOT NULL DEFAULT '',
    creado_en          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    actualizado_en     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    entregado_en       TIMESTAMPTZ,
    cancelado_en       TIMESTAMPTZ
);

CREATE TABLE public.orden_items (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    orden_id         UUID NOT NULL REFERENCES public.ordenes(id) ON DELETE CASCADE,
    producto_id      UUID NOT NULL REFERENCES public.productos(id) ON DELETE RESTRICT,
    titulo_snapshot  TEXT NOT NULL,
    precio_unitario  NUMERIC(10, 2) NOT NULL CHECK (precio_unitario > 0),
    cantidad         INT NOT NULL CHECK (cantidad > 0),
    subtotal         NUMERIC(10, 2) NOT NULL CHECK (subtotal >= 0)
);

CREATE INDEX idx_ordenes_comprador      ON public.ordenes(comprador_id, creado_en DESC);
CREATE INDEX idx_ordenes_emprendimiento ON public.ordenes(emprendimiento_id, creado_en DESC);
CREATE INDEX idx_ordenes_estado         ON public.ordenes(estado);

-- ----------------------------------------------------------------------------
-- 6. CHAT Y BLOQUEO PERSISTENTE
-- ----------------------------------------------------------------------------
CREATE TABLE public.conversaciones (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    comprador_id       UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    emprendimiento_id  UUID NOT NULL REFERENCES public.emprendimientos(id) ON DELETE CASCADE,
    producto_id        UUID REFERENCES public.productos(id) ON DELETE SET NULL,
    orden_id           UUID REFERENCES public.ordenes(id) ON DELETE SET NULL,
    ultimo_mensaje     TEXT NOT NULL DEFAULT '',
    actualizado_en     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    bloqueado_por      UUID REFERENCES public.usuarios(id) ON DELETE SET NULL,
    bloqueado_en       TIMESTAMPTZ,
    UNIQUE (comprador_id, emprendimiento_id)
);

CREATE TABLE public.mensajes (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversacion_id  UUID NOT NULL REFERENCES public.conversaciones(id) ON DELETE CASCADE,
    remitente_id     UUID NOT NULL REFERENCES public.usuarios(id) ON DELETE CASCADE,
    contenido        TEXT NOT NULL,
    leido            BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_mensajes_conv_fecha ON public.mensajes(conversacion_id, creado_en ASC);

CREATE OR REPLACE FUNCTION public.validar_bloqueo_antes_de_mensaje()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_bloqueado_por UUID;
BEGIN
    SELECT bloqueado_por
    INTO v_bloqueado_por
    FROM public.conversaciones
    WHERE id = NEW.conversacion_id;

    IF v_bloqueado_por IS NOT NULL THEN
        RAISE EXCEPTION 'Esta conversacion se encuentra bloqueada.';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_validar_bloqueo_mensaje
BEFORE INSERT ON public.mensajes
FOR EACH ROW
EXECUTE FUNCTION public.validar_bloqueo_antes_de_mensaje();

CREATE OR REPLACE FUNCTION public.actualizar_cabecera_conversacion()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE public.conversaciones
    SET ultimo_mensaje = NEW.contenido,
        actualizado_en = NEW.creado_en
    WHERE id = NEW.conversacion_id;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_actualizar_conversacion
AFTER INSERT ON public.mensajes
FOR EACH ROW
EXECUTE FUNCTION public.actualizar_cabecera_conversacion();

-- ----------------------------------------------------------------------------
-- 7. FUNCIONES TRANSACCIONALES DE ORDENES Y STOCK
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.crear_orden_con_stock(
    p_comprador_id      UUID,
    p_emprendimiento_id UUID,
    p_tipo_entrega      TEXT,
    p_direccion_punto   TEXT,
    p_metodo_pago       TEXT,
    p_comprobante_url   TEXT,
    p_codigo_operacion  TEXT,
    p_notas             TEXT,
    p_items             JSONB
)
RETURNS UUID
LANGUAGE plpgsql
AS $$
DECLARE
    v_orden_id      UUID;
    v_codigo        TEXT;
    v_total         NUMERIC(10, 2) := 0;
    v_item          JSONB;
    v_prod          RECORD;
    v_cant          INT;
    v_subtotal      NUMERIC(10, 2);
BEGIN
    IF p_items IS NULL OR jsonb_array_length(p_items) = 0 THEN
        RAISE EXCEPTION 'El pedido debe contener al menos un producto.';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM public.conversaciones
        WHERE comprador_id = p_comprador_id
          AND emprendimiento_id = p_emprendimiento_id
          AND bloqueado_por IS NOT NULL
    ) THEN
        RAISE EXCEPTION 'Este emprendimiento no esta disponible para realizar pedidos en este momento.';
    END IF;

    v_codigo := 'UNP-' || UPPER(SUBSTR(REPLACE(gen_random_uuid()::TEXT, '-', ''), 1, 6));

    INSERT INTO public.ordenes (
        codigo_orden, comprador_id, emprendimiento_id,
        tipo_entrega, direccion_o_punto, metodo_pago,
        comprobante_url, codigo_operacion, total, notas_comprador
    )
    VALUES (
        v_codigo, p_comprador_id, p_emprendimiento_id,
        p_tipo_entrega, p_direccion_punto, p_metodo_pago,
        p_comprobante_url, COALESCE(p_codigo_operacion, ''), 0, COALESCE(p_notas, '')
    )
    RETURNING id INTO v_orden_id;

    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
    LOOP
        v_cant := (v_item->>'cantidad')::INT;
        IF v_cant <= 0 THEN
            RAISE EXCEPTION 'Cantidad invalida para producto.';
        END IF;

        SELECT id, titulo, precio, stock, estado, emprendimiento_id
        INTO v_prod
        FROM public.productos
        WHERE id = (v_item->>'producto_id')::UUID
        FOR UPDATE;

        IF NOT FOUND THEN RAISE EXCEPTION 'Producto no encontrado.'; END IF;
        IF v_prod.emprendimiento_id <> p_emprendimiento_id THEN
            RAISE EXCEPTION 'El producto % no pertenece al emprendimiento.', v_prod.titulo;
        END IF;
        IF v_prod.estado <> 'ACTIVO' THEN
            RAISE EXCEPTION 'El producto % ya no esta disponible.', v_prod.titulo;
        END IF;
        IF v_prod.stock < v_cant THEN
            RAISE EXCEPTION 'Stock insuficiente para % (disponible: %).', v_prod.titulo, v_prod.stock;
        END IF;

        UPDATE public.productos SET stock = stock - v_cant WHERE id = v_prod.id;

        v_subtotal := v_prod.precio * v_cant;
        v_total := v_total + v_subtotal;

        INSERT INTO public.orden_items (
            orden_id, producto_id, titulo_snapshot, precio_unitario, cantidad, subtotal
        ) VALUES (
            v_orden_id, v_prod.id, v_prod.titulo, v_prod.precio, v_cant, v_subtotal
        );
    END LOOP;

    UPDATE public.ordenes SET total = v_total, actualizado_en = NOW() WHERE id = v_orden_id;
    RETURN v_orden_id;
END;
$$;

CREATE OR REPLACE FUNCTION public.actualizar_estado_orden(
    p_orden_id     UUID,
    p_nuevo_estado TEXT,
    p_motivo       TEXT DEFAULT '',
    p_resuelto_por TEXT DEFAULT ''
)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    v_estado_actual TEXT;
    v_it            RECORD;
BEGIN
    SELECT estado INTO v_estado_actual
    FROM public.ordenes
    WHERE id = p_orden_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Orden no encontrada.';
    END IF;

    IF v_estado_actual = p_nuevo_estado THEN
        RETURN;
    END IF;

    IF v_estado_actual IN ('ENTREGADO', 'CANCELADO') THEN
        RAISE EXCEPTION 'No se puede modificar una orden en estado %.', v_estado_actual;
    END IF;

    IF p_nuevo_estado = 'CANCELADO' THEN
        FOR v_it IN SELECT producto_id, cantidad FROM public.orden_items WHERE orden_id = p_orden_id
        LOOP
            UPDATE public.productos
            SET stock = stock + v_it.cantidad
            WHERE id = v_it.producto_id;
        END LOOP;
    END IF;

    UPDATE public.ordenes
    SET estado         = p_nuevo_estado,
        actualizado_en = NOW(),
        entregado_en   = CASE WHEN p_nuevo_estado = 'ENTREGADO' THEN NOW() ELSE entregado_en END,
        cancelado_en   = CASE WHEN p_nuevo_estado = 'CANCELADO' THEN NOW() ELSE cancelado_en END,
        motivo_cierre  = CASE WHEN COALESCE(TRIM(p_motivo), '') <> '' THEN TRIM(p_motivo) ELSE motivo_cierre END,
        resuelto_por   = CASE WHEN COALESCE(TRIM(p_resuelto_por), '') <> '' THEN TRIM(p_resuelto_por) ELSE resuelto_por END
    WHERE id = p_orden_id;
END;
$$;

-- ============================================================================
-- 8. SEED DE DATOS REALISTAS (PIURA & UNIVERSIDAD NACIONAL DE PIURA)
-- ============================================================================

-- 8.1 CATEGORIAS
INSERT INTO public.categorias (id, nombre, icono, orden, activa)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'Alimentos y Postres', 'fastfood',  1, TRUE),
    ('11111111-1111-1111-1111-111111111102', 'Apuntes y Papelería', 'menu_book', 2, TRUE),
    ('11111111-1111-1111-1111-111111111103', 'Moda y Accesorios',   'checkroom', 3, TRUE),
    ('11111111-1111-1111-1111-111111111104', 'Tecnología',          'devices',   4, TRUE),
    ('11111111-1111-1111-1111-111111111105', 'Artesanía Piurana',   'palette',   5, TRUE),
    ('11111111-1111-1111-1111-111111111106', 'Servicios UNP',       'build',     6, TRUE);

-- 8.2 USUARIOS (2 ADMINS + 8 EMPRENDEDORES + 6 COMPRADORES)
INSERT INTO public.usuarios (id, dni, nombre, correo, telefono, password_hash, rol, zona_piura, creado_en)
VALUES
    -- Administradores
    (
        '22222222-2222-2222-2222-222222222201',
        '70451289',
        'Rodrigo Alzamora Seminario',
        'admin@emprendepiura.pe',
        '969102340',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'ADMIN',
        'Campus UNP',
        NOW() - INTERVAL '60 days'
    ),
    (
        '22222222-2222-2222-2222-222222222202',
        '45892310',
        'Carmen Rosa Távara Vílchez',
        'moderacion@emprendepiura.pe',
        '969204511',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'ADMIN',
        'Piura Centro',
        NOW() - INTERVAL '55 days'
    ),

    -- Emprendedores (6 con tienda aprobada)
    (
        '22222222-2222-2222-2222-222222222203',
        '72841950',
        'Valeria Mendoza Chiroque',
        'valeria.mendoza@unp.edu.pe',
        '969315820',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Campus UNP',
        NOW() - INTERVAL '45 days'
    ),
    (
        '22222222-2222-2222-2222-222222222204',
        '71563204',
        'Carlos Eduardo Chunga Silupú',
        'carlos.chunga@unp.edu.pe',
        '969428715',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Piura Centro',
        NOW() - INTERVAL '42 days'
    ),
    (
        '22222222-2222-2222-2222-222222222205',
        '73918422',
        'Diego Armando Palacios Ipanaqué',
        'diego.palacios@unp.edu.pe',
        '969531904',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Castilla',
        NOW() - INTERVAL '38 days'
    ),
    (
        '22222222-2222-2222-2222-222222222206',
        '74102938',
        'Fiorella del Pilar Sernaqué Cruz',
        'fiorella.sernaque@unp.edu.pe',
        '969642180',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Miraflores / Los Ejidos',
        NOW() - INTERVAL '35 days'
    ),
    (
        '22222222-2222-2222-2222-222222222207',
        '72384715',
        'Jesús Alberto Yarlequé Morales',
        'jesus.yarleque@unp.edu.pe',
        '969753492',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Campus UNP',
        NOW() - INTERVAL '30 days'
    ),
    (
        '22222222-2222-2222-2222-222222222208',
        '70984512',
        'Milagros Alejandra Timaná Nima',
        'milagros.timana@unp.edu.pe',
        '969864201',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'EMPRENDEDOR',
        'Castilla',
        NOW() - INTERVAL '27 days'
    ),

    -- Solicitante de tienda PENDIENTE y titular de tienda SUSPENDIDA
    (
        '22222222-2222-2222-2222-222222222209',
        '75620194',
        'Kevin Alexander Purizaca Juárez',
        'kevin.purizaca@unp.edu.pe',
        '969910384',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Campus UNP',
        NOW() - INTERVAL '14 days'
    ),
    (
        '22222222-2222-2222-2222-222222222210',
        '48129375',
        'Brenda Lucero Córdova Panta',
        'brenda.cordova@gmail.com',
        '969921475',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Veintiséis de Octubre',
        NOW() - INTERVAL '20 days'
    ),

    -- Compradores
    (
        '22222222-2222-2222-2222-222222222211',
        '74829103',
        'Marco Antonio García Morales',
        'marco.garcia@unp.edu.pe',
        '969445120',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Castilla',
        NOW() - INTERVAL '25 days'
    ),
    (
        '22222222-2222-2222-2222-222222222212',
        '73194820',
        'Lucía Fernanda Flores Seminario',
        'lucia.flores@unp.edu.pe',
        '969556231',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Piura Centro',
        NOW() - INTERVAL '22 days'
    ),
    (
        '22222222-2222-2222-2222-222222222213',
        '72650184',
        'Sebastián Alejandro Rojas Tume',
        'sebastian.rojas@unp.edu.pe',
        '969667342',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Campus UNP',
        NOW() - INTERVAL '18 days'
    ),
    (
        '22222222-2222-2222-2222-222222222214',
        '75019283',
        'Camila Valentina Herrera Neyra',
        'camila.herrera@unp.edu.pe',
        '969778453',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Veintiséis de Octubre',
        NOW() - INTERVAL '12 days'
    ),
    (
        '22222222-2222-2222-2222-222222222215',
        '71928374',
        'Piero Gabriel Navarro Litano',
        'piero.navarro@unp.edu.pe',
        '969889564',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Miraflores / Los Ejidos',
        NOW() - INTERVAL '9 days'
    ),
    (
        '22222222-2222-2222-2222-222222222216',
        '76381920',
        'Andrea Sofía Castillo Benites',
        'andrea.castillo@unp.edu.pe',
        '969334675',
        encode(digest('UNP_MARKET_2026:123456', 'sha256'), 'hex'),
        'COMPRADOR',
        'Campus UNP',
        NOW() - INTERVAL '5 days'
    );

-- 8.3 EMPRENDIMIENTOS (6 APROBADOS + 1 PENDIENTE + 1 SUSPENDIDO)
INSERT INTO public.emprendimientos (
    id, usuario_id, nombre_tienda, descripcion, categoria_principal,
    zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
    estado, motivo_revision, creado_en
)
VALUES
    (
        '33333333-3333-3333-3333-333333333301',
        '22222222-2222-2222-2222-222222222203',
        'Dulces & Snacks UNP',
        'Chocotejas artesanales de algarrobina, natilla piurana, brownies y chifles recién preparados para la comunidad universitaria.',
        'Alimentos y Postres',
        'Campus UNP',
        'Explanada / Comedor UNP',
        '969315820',
        '969315820',
        'APROBADO',
        'Verificado con carné universitario UNP.',
        NOW() - INTERVAL '44 days'
    ),
    (
        '33333333-3333-3333-3333-333333333302',
        '22222222-2222-2222-2222-222222222204',
        'Norte Artesanal Catacaos',
        'Sombreros de paja toquilla tejidos a mano en Catacaos, filigrana norteña, bolsos de fibra natural y regalos típicos piuranos.',
        'Artesanía Piurana',
        'Piura Centro',
        'Plaza de Armas de Piura',
        '969428715',
        '969428715',
        'APROBADO',
        'Taller familiar verificado en Catacaos y entregas en Piura.',
        NOW() - INTERVAL '40 days'
    ),
    (
        '33333333-3333-3333-3333-333333333303',
        '22222222-2222-2222-2222-222222222205',
        'Tech & Apuntes UNP',
        'Accesorios para laptops, periféricos, mantenimiento preventivo con pasta térmica y asesoría técnica para estudiantes de Ingeniería.',
        'Tecnología',
        'Castilla',
        'Puerta Principal UNP',
        '969531904',
        '969531904',
        'APROBADO',
        'Aprobado sin observaciones.',
        NOW() - INTERVAL '36 days'
    ),
    (
        '33333333-3333-3333-3333-333333333304',
        '22222222-2222-2222-2222-222222222206',
        'Pima Studio Piura',
        'Polos 100% algodón pima, tote bags estampadas, gorras y accesorios ligeros pensados para el calor piurano.',
        'Moda y Accesorios',
        'Miraflores / Los Ejidos',
        'Open Plaza Castilla',
        '969642180',
        '969642180',
        'APROBADO',
        'Catálogo y calidad textil validados.',
        NOW() - INTERVAL '33 days'
    ),
    (
        '33333333-3333-3333-3333-333333333305',
        '22222222-2222-2222-2222-222222222207',
        'Copias & Guías Ingeniería UNP',
        'Anillados, packs de papelería estética, formularios plastificados de Cálculo/Física y exámenes pasados resueltos.',
        'Apuntes y Papelería',
        'Campus UNP',
        'Facultad de Ingeniería Industrial',
        '969753492',
        '969753492',
        'APROBADO',
        'Aprobado para entregas dentro del campus.',
        NOW() - INTERVAL '28 days'
    ),
    (
        '33333333-3333-3333-3333-333333333306',
        '22222222-2222-2222-2222-222222222208',
        'Café & Desayunos El Algarrobo',
        'Café de Canchaque molido artesanalmente, cold brew helado, sándwiches de pollo deshilachado y jugos naturales al paso.',
        'Alimentos y Postres',
        'Castilla',
        'Puerta Principal UNP',
        '969864201',
        '969864201',
        'APROBADO',
        'Aprobado con horario matutino y vespertino.',
        NOW() - INTERVAL '25 days'
    ),
    (
        '33333333-3333-3333-3333-333333333307',
        '22222222-2222-2222-2222-222222222209',
        'Impresiones 3D & Electrónica UNP',
        'Impresión 3D en PLA/PETG para maquetas y prototipos, venta de placas Arduino/ESP32 y sensores para cursos de robótica.',
        'Servicios UNP',
        'Campus UNP',
        'Facultad de Ingeniería Industrial',
        '969910384',
        '969910384',
        'PENDIENTE',
        '',
        NOW() - INTERVAL '2 days'
    ),
    (
        '33333333-3333-3333-3333-333333333308',
        '22222222-2222-2222-2222-222222222210',
        'Accesorios Sol de Piura',
        'Lentes de sol, pulseras y relojes casuales con entregas en Veintiséis de Octubre y Real Plaza.',
        'Moda y Accesorios',
        'Veintiséis de Octubre',
        'Real Plaza Piura',
        '969921475',
        '969921475',
        'SUSPENDIDO',
        'Suspendido temporalmente por incumplimiento de entregas coordinadas.',
        NOW() - INTERVAL '19 days'
    );

-- 8.4 PRODUCTOS (24 PRODUCTOS REALISTAS: 4 POR CADA EMPRENDIMIENTO APROBADO)
INSERT INTO public.productos (
    id, emprendimiento_id, categoria_id, titulo, descripcion, precio, stock, imagen_url, zona_piura, estado, destacado, creado_en
)
VALUES
    -- Tienda 1: Dulces & Snacks UNP
    (
        '44444444-4444-4444-4444-444444444401',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Caja x6 Chocotejas de Algarrobina y Pecana',
        'Chocotejas caseras rellenas de manjar blanco de olla, pecana tostada y toque de algarrobina piurana. Entrega entre clases en la Explanada.',
        15.00, 18,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-01.jpg',
        'Campus UNP', 'ACTIVO', TRUE, NOW() - INTERVAL '20 days'
    ),
    (
        '44444444-4444-4444-4444-444444444402',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Chifles Piuranos Crocantes + Cancha Serrana (250g)',
        'Plátano bellaco verde frito al día con sal de Sechura y cancha crocante. Bolsa resellable ideal para media tarde.',
        8.50, 30,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-02.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '19 days'
    ),
    (
        '44444444-4444-4444-4444-444444444403',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Natilla Piurana Tradicional de Leche de Cabra (500g)',
        'Receta tradicional en frasco de vidrio sellado. Ideal para compartir o llevar a casa. Recojo en Puerta Principal UNP o Castilla.',
        18.00, 12,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-03.jpg',
        'Castilla', 'ACTIVO', TRUE, NOW() - INTERVAL '18 days'
    ),
    (
        '44444444-4444-4444-4444-444444444404',
        '33333333-3333-3333-3333-333333333301',
        '11111111-1111-1111-1111-111111111101',
        'Pack x4 Brownies Melcochudos con Fudge y Nueces',
        'Horneados cada mañana con cacao de Morropón. Presentación en cajita kraft con servilletas.',
        14.00, 9,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-04.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '10 days'
    ),

    -- Tienda 2: Norte Artesanal Catacaos
    (
        '44444444-4444-4444-4444-444444444405',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Sombrero de Paja Toquilla Catacaos (Tejido Fino)',
        'Tejido artesanalmente en Catacaos con cinta negra ajustable. Protección fresca y ligera para el sol piurano y salidas de campo.',
        48.00, 10,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-05.jpg',
        'Piura Centro', 'ACTIVO', TRUE, NOW() - INTERVAL '22 days'
    ),
    (
        '44444444-4444-4444-4444-444444444406',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Bolso Tejido Artesanal de Fibra Natural con Forro',
        'Hecho a mano por artesanas de Narihualá y Catacaos. Resistente, con cierre interno y espacio para cuadernos A4.',
        32.00, 11,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-06.jpg',
        'Piura Centro', 'ACTIVO', FALSE, NOW() - INTERVAL '17 days'
    ),
    (
        '44444444-4444-4444-4444-444444444407',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Aretes de Filigrana en Plata 950 Diseño Dormilona',
        'Trabajo tradicional de orfebres de Catacaos en plata 950 certificada. Incluye estuche de regalo.',
        75.00, 5,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-07.jpg',
        'Piura Centro', 'ACTIVO', TRUE, NOW() - INTERVAL '14 days'
    ),
    (
        '44444444-4444-4444-4444-444444444408',
        '33333333-3333-3333-3333-333333333302',
        '11111111-1111-1111-1111-111111111105',
        'Individuales de Paja Toquilla (Set x4 Unidades)',
        'Tejido natural de 32 cm de diámetro, fáciles de limpiar. Edición limitada.',
        42.00, 4,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-08.jpg',
        'Piura Centro', 'PAUSADO', FALSE, NOW() - INTERVAL '12 days'
    ),

    -- Tienda 3: Tech & Apuntes UNP
    (
        '44444444-4444-4444-4444-444444444409',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111104',
        'Soporte Plegable de Aluminio para Laptop (13" a 17")',
        'Base ergonómica regulable en 6 ángulos con topes antideslizantes y funda de tela. Mejora la ventilación de tu laptop.',
        34.00, 14,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-09.jpg',
        'Castilla', 'ACTIVO', TRUE, NOW() - INTERVAL '21 days'
    ),
    (
        '44444444-4444-4444-4444-444444444410',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111106',
        'Mantenimiento Preventivo + Pasta Térmica Arctic MX-4',
        'Limpieza interna completa de ventiladores, cambio de pasta térmica y optimización de Windows/Linux en el mismo día.',
        45.00, 8,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-10.jpg',
        'Castilla', 'ACTIVO', TRUE, NOW() - INTERVAL '19 days'
    ),
    (
        '44444444-4444-4444-4444-444444444411',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111104',
        'Hub USB-C 6 en 1 (HDMI 4K, 3x USB 3.0, SD/TF)',
        'Carcasa de aluminio disipador, plug & play para exposiciones en proyector y transferencia rápida de archivos.',
        59.00, 7,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-11.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '11 days'
    ),
    (
        '44444444-4444-4444-4444-444444444412',
        '33333333-3333-3333-3333-333333333303',
        '11111111-1111-1111-1111-111111111104',
        'Mouse Inalámbrico Silencioso Dual (Bluetooth + USB)',
        'Batería recargable por USB-C, 3 niveles de DPI y clic silencioso ideal para estudiar en la Biblioteca Central UNP.',
        38.00, 10,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-12.jpg',
        'Castilla', 'ACTIVO', FALSE, NOW() - INTERVAL '7 days'
    ),

    -- Tienda 4: Pima Studio Piura
    (
        '44444444-4444-4444-4444-444444444413',
        '33333333-3333-3333-3333-333333333304',
        '11111111-1111-1111-1111-111111111103',
        'Polo Algodón Pima Piurano Oversize (Tallas S, M, L)',
        'Algodón pima 100% jersey 20/1 súper fresco para el clima de Piura. Colores: blanco hueso, arena y negro.',
        38.00, 20,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-13.jpg',
        'Miraflores / Los Ejidos', 'ACTIVO', TRUE, NOW() - INTERVAL '18 days'
    ),
    (
        '44444444-4444-4444-4444-444444444414',
        '33333333-3333-3333-3333-333333333304',
        '11111111-1111-1111-1111-111111111103',
        'Tote Bag de Tocuyo Grueso Estampado "Sol de Piura"',
        'Bolsa ecológica reforzada con bolsillo interno para celular y llaves. Entra una laptop de 15 pulgadas sin problema.',
        22.00, 16,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-14.jpg',
        'Miraflores / Los Ejidos', 'ACTIVO', FALSE, NOW() - INTERVAL '15 days'
    ),
    (
        '44444444-4444-4444-4444-444444444415',
        '33333333-3333-3333-3333-333333333304',
        '11111111-1111-1111-1111-111111111103',
        'Gorra Drill Bordada Minimalista (Unisex)',
        'Visera curva con hebilla metálica trasera, tela respirable en colores beige, verde olivo y azul marino.',
        28.00, 12,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-15.jpg',
        'Castilla', 'ACTIVO', FALSE, NOW() - INTERVAL '9 days'
    ),
    (
        '44444444-4444-4444-4444-444444444416',
        '33333333-3333-3333-3333-333333333304',
        '11111111-1111-1111-1111-111111111103',
        'Pack x3 Medias Deportivas Algodón Peinado',
        'Puño suave que no aprieta y planta acolchada. Talla estándar 37-43.',
        19.00, 22,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-16.jpg',
        'Miraflores / Los Ejidos', 'ACTIVO', FALSE, NOW() - INTERVAL '6 days'
    ),

    -- Tienda 5: Copias & Guías Ingeniería UNP
    (
        '44444444-4444-4444-4444-444444444417',
        '33333333-3333-3333-3333-333333333305',
        '11111111-1111-1111-1111-111111111102',
        'Kit Apuntes + Cuaderno Anillado A4 Ingeniería (180 hojas)',
        'Cuaderno cuadriculado pasta dura laminada, 5 separadores de colores, 4 resaltadores pastel y block de notas adhesivas.',
        24.00, 15,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-17.jpg',
        'Campus UNP', 'ACTIVO', TRUE, NOW() - INTERVAL '16 days'
    ),
    (
        '44444444-4444-4444-4444-444444444418',
        '33333333-3333-3333-3333-333333333305',
        '11111111-1111-1111-1111-111111111102',
        'Guía Resuelta de Cálculo I y II (Exámenes UNP 2021-2025)',
        'Compendio anillado de 110 páginas con prácticas calificadas, parciales y finales resueltos paso a paso.',
        16.00, 20,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-18.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '13 days'
    ),
    (
        '44444444-4444-4444-4444-444444444419',
        '33333333-3333-3333-3333-333333333305',
        '11111111-1111-1111-1111-111111111102',
        'Formulario Plastificado de Física, Derivadas e Integrales',
        'Juego de 3 láminas doble cara tamaño A5 plastificadas en mica gruesa resistente a humedad.',
        7.00, 35,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-19.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '11 days'
    ),
    (
        '44444444-4444-4444-4444-444444444420',
        '33333333-3333-3333-3333-333333333305',
        '11111111-1111-1111-1111-111111111106',
        'Servicio de Impresión a Color + Anillado (Hasta 50 hojas)',
        'Envías tu PDF por el chat y recoges tu trabajo impreso y anillado en Facultad de Ingeniería Industrial en 20 minutos.',
        12.50, 25,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-20.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '8 days'
    ),

    -- Tienda 6: Café & Desayunos El Algarrobo
    (
        '44444444-4444-4444-4444-444444444421',
        '33333333-3333-3333-3333-333333333306',
        '11111111-1111-1111-1111-111111111101',
        'Café Molido Artesanal de Canchaque (Bolsa 250g)',
        'Tueste medio con notas a chocolate y panela, cultivado en la sierra de Piura. Molido fino para cafetera o prensa francesa.',
        24.00, 14,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-21.jpg',
        'Castilla', 'ACTIVO', TRUE, NOW() - INTERVAL '15 days'
    ),
    (
        '44444444-4444-4444-4444-444444444422',
        '33333333-3333-3333-3333-333333333306',
        '11111111-1111-1111-1111-111111111101',
        'Cold Brew Piurano de Café de Altura (Botella 350ml)',
        'Extracción en frío de 16 horas, suave y refrescante. Sin azúcar añadida, ideal para estudiar con calor.',
        9.50, 20,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-22.jpg',
        'Campus UNP', 'ACTIVO', FALSE, NOW() - INTERVAL '10 days'
    ),
    (
        '44444444-4444-4444-4444-444444444423',
        '33333333-3333-3333-3333-333333333306',
        '11111111-1111-1111-1111-111111111101',
        'Combo Desayuno UNP: Sándwich de Pollo + Jugo de Maracuyá',
        'Pan ciabatta fresco con pollo deshilachado, palta y crema de aceituna + vaso de 400ml de maracuyá helado.',
        11.00, 16,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-23.jpg',
        'Campus UNP', 'ACTIVO', TRUE, NOW() - INTERVAL '5 days'
    ),
    (
        '44444444-4444-4444-4444-444444444424',
        '33333333-3333-3333-3333-333333333306',
        '11111111-1111-1111-1111-111111111101',
        'Algarrobina Pura de Tambogrande (Botella de Vidrio 500g)',
        '100% concentrado natural de algarrobo sin preservantes. Perfecta para jugos, postres y desayunos.',
        20.00, 11,
        'https://emprendepiura-media.s3.us-east-1.amazonaws.com/productos/prod-24.jpg',
        'Castilla', 'ACTIVO', FALSE, NOW() - INTERVAL '4 days'
    );

-- 8.5 ORDENES DE PRUEBA (CUBRIENDO TODOS LOS ESTADOS)
INSERT INTO public.ordenes (
    id, codigo_orden, comprador_id, emprendimiento_id,
    tipo_entrega, direccion_o_punto, metodo_pago, codigo_operacion,
    total, estado, notas_comprador, motivo_cierre, resuelto_por,
    creado_en, actualizado_en, entregado_en, cancelado_en
)
VALUES
    -- Orden 1: ENTREGADO (Marco compra a Dulces & Snacks UNP)
    (
        '55555555-5555-5555-5555-555555555501',
        'UNP-A10294',
        '22222222-2222-2222-2222-222222222211',
        '33333333-3333-3333-3333-333333333301',
        'PUNTO_ENCUENTRO',
        'Explanada / Comedor UNP',
        'YAPE_PLIN',
        'YAP-884120',
        38.50,
        'ENTREGADO',
        'Salgo de clase a las 11:00 a.m. por el comedor.',
        'Entregado conforme con PIN verificado.',
        'EMPRENDEDOR',
        NOW() - INTERVAL '6 days',
        NOW() - INTERVAL '5 days 22 hours',
        NOW() - INTERVAL '5 days 22 hours',
        NULL
    ),
    -- Orden 2: ENTREGADO (Lucia compra a Norte Artesanal Catacaos)
    (
        '55555555-5555-5555-5555-555555555502',
        'UNP-B20481',
        '22222222-2222-2222-2222-222222222212',
        '33333333-3333-3333-3333-333333333302',
        'PUNTO_ENCUENTRO',
        'Plaza de Armas de Piura',
        'CONTRA_ENTREGA',
        '',
        80.00,
        'ENTREGADO',
        'Pago en efectivo exacto frente a la catedral.',
        'Entregado y pagado en efectivo.',
        'EMPRENDEDOR',
        NOW() - INTERVAL '4 days',
        NOW() - INTERVAL '3 days 20 hours',
        NOW() - INTERVAL '3 days 20 hours',
        NULL
    ),
    -- Orden 3: EN_CAMINO (Sebastian compra a Tech & Apuntes UNP)
    (
        '55555555-5555-5555-5555-555555555503',
        'UNP-C30915',
        '22222222-2222-2222-2222-222222222213',
        '33333333-3333-3333-3333-333333333303',
        'DELIVERY',
        'Av. Progreso 1420, Urb. Miraflores, Castilla',
        'YAPE_PLIN',
        'PLN-559301',
        72.00,
        'EN_CAMINO',
        'Llamar al llegar al portón azul.',
        '',
        '',
        NOW() - INTERVAL '1 day',
        NOW() - INTERVAL '3 hours',
        NULL,
        NULL
    ),
    -- Orden 4: CONFIRMADO (Camila compra a Pima Studio Piura)
    (
        '55555555-5555-5555-5555-555555555504',
        'UNP-D41207',
        '22222222-2222-2222-2222-222222222214',
        '33333333-3333-3333-3333-333333333304',
        'PUNTO_ENCUENTRO',
        'Open Plaza Castilla',
        'YAPE_PLIN',
        'YAP-993014',
        60.00,
        'CONFIRMADO',
        'Polo talla M color arena por favor.',
        '',
        '',
        NOW() - INTERVAL '18 hours',
        NOW() - INTERVAL '10 hours',
        NULL,
        NULL
    ),
    -- Orden 5: PENDIENTE (Marco compra a Cafe & Desayunos El Algarrobo)
    (
        '55555555-5555-5555-5555-555555555505',
        'UNP-E51833',
        '22222222-2222-2222-2222-222222222211',
        '33333333-3333-3333-3333-333333333306',
        'PUNTO_ENCUENTRO',
        'Puerta Principal UNP',
        'CONTRA_ENTREGA',
        '',
        31.50,
        'PENDIENTE',
        'Sin hielo en el jugo de maracuyá, gracias.',
        '',
        '',
        NOW() - INTERVAL '2 hours',
        NOW() - INTERVAL '2 hours',
        NULL,
        NULL
    ),
    -- Orden 6: CANCELADO (Piero cancela pedido en Copias & Guias)
    (
        '55555555-5555-5555-5555-555555555506',
        'UNP-F62090',
        '22222222-2222-2222-2222-222222222215',
        '33333333-3333-3333-3333-333333333305',
        'PUNTO_ENCUENTRO',
        'Facultad de Ingeniería Industrial',
        'CONTRA_ENTREGA',
        '',
        23.00,
        'CANCELADO',
        'Lo necesito para hoy antes de la 1 p.m.',
        'Comprador reprogramó compra para la siguiente semana.',
        'COMPRADOR',
        NOW() - INTERVAL '3 days',
        NOW() - INTERVAL '2 days 20 hours',
        NULL,
        NOW() - INTERVAL '2 days 20 hours'
    );

-- 8.6 ITEMS DE ORDENES
INSERT INTO public.orden_items (orden_id, producto_id, titulo_snapshot, precio_unitario, cantidad, subtotal)
VALUES
    -- Orden 1 (Total: 38.50)
    ('55555555-5555-5555-5555-555555555501', '44444444-4444-4444-4444-444444444401', 'Caja x6 Chocotejas de Algarrobina y Pecana', 15.00, 2, 30.00),
    ('55555555-5555-5555-5555-555555555501', '44444444-4444-4444-4444-444444444402', 'Chifles Piuranos Crocantes + Cancha Serrana (250g)', 8.50, 1, 8.50),

    -- Orden 2 (Total: 80.00)
    ('55555555-5555-5555-5555-555555555502', '44444444-4444-4444-4444-444444444405', 'Sombrero de Paja Toquilla Catacaos (Tejido Fino)', 48.00, 1, 48.00),
    ('55555555-5555-5555-5555-555555555502', '44444444-4444-4444-4444-444444444406', 'Bolso Tejido Artesanal de Fibra Natural con Forro', 32.00, 1, 32.00),

    -- Orden 3 (Total: 72.00)
    ('55555555-5555-5555-5555-555555555503', '44444444-4444-4444-4444-444444444409', 'Soporte Plegable de Aluminio para Laptop (13" a 17")', 34.00, 1, 34.00),
    ('55555555-5555-5555-5555-555555555503', '44444444-4444-4444-4444-444444444412', 'Mouse Inalámbrico Silencioso Dual (Bluetooth + USB)', 38.00, 1, 38.00),

    -- Orden 4 (Total: 60.00)
    ('55555555-5555-5555-5555-555555555504', '44444444-4444-4444-4444-444444444413', 'Polo Algodón Pima Piurano Oversize (Tallas S, M, L)', 38.00, 1, 38.00),
    ('55555555-5555-5555-5555-555555555504', '44444444-4444-4444-4444-444444444414', 'Tote Bag de Tocuyo Grueso Estampado "Sol de Piura"', 22.00, 1, 22.00),

    -- Orden 5 (Total: 31.50)
    ('55555555-5555-5555-5555-555555555505', '44444444-4444-4444-4444-444444444423', 'Combo Desayuno UNP: Sándwich de Pollo + Jugo de Maracuyá', 11.00, 2, 22.00),
    ('55555555-5555-5555-5555-555555555505', '44444444-4444-4444-4444-444444444422', 'Cold Brew Piurano de Café de Altura (Botella 350ml)', 9.50, 1, 9.50),

    -- Orden 6 (Total: 23.00)
    ('55555555-5555-5555-5555-555555555506', '44444444-4444-4444-4444-444444444418', 'Guía Resuelta de Cálculo I y II (Exámenes UNP 2021-2025)', 16.00, 1, 16.00),
    ('55555555-5555-5555-5555-555555555506', '44444444-4444-4444-4444-444444444419', 'Formulario Plastificado de Física, Derivadas e Integrales', 7.00, 1, 7.00);

-- 8.7 CONVERSACIONES Y MENSAJES REALISTAS
-- (El trigger trg_actualizar_conversacion actualiza ultimo_mensaje y actualizado_en)
INSERT INTO public.conversaciones (id, comprador_id, emprendimiento_id, producto_id, orden_id)
VALUES
    (
        '66666666-6666-6666-6666-666666666601',
        '22222222-2222-2222-2222-222222222211',
        '33333333-3333-3333-3333-333333333301',
        '44444444-4444-4444-4444-444444444401',
        '55555555-5555-5555-5555-555555555501'
    ),
    (
        '66666666-6666-6666-6666-666666666602',
        '22222222-2222-2222-2222-222222222213',
        '33333333-3333-3333-3333-333333333303',
        '44444444-4444-4444-4444-444444444409',
        '55555555-5555-5555-5555-555555555503'
    ),
    (
        '66666666-6666-6666-6666-666666666603',
        '22222222-2222-2222-2222-222222222214',
        '33333333-3333-3333-3333-333333333304',
        '44444444-4444-4444-4444-444444444413',
        '55555555-5555-5555-5555-555555555504'
    ),
    (
        '66666666-6666-6666-6666-666666666604',
        '22222222-2222-2222-2222-222222222216',
        '33333333-3333-3333-3333-333333333303',
        '44444444-4444-4444-4444-444444444410',
        NULL
    );

INSERT INTO public.mensajes (conversacion_id, remitente_id, contenido, leido, creado_en)
VALUES
    -- Conversacion 1: Marco <-> Valeria (Dulces & Snacks UNP)
    ('66666666-6666-6666-6666-666666666601', '22222222-2222-2222-2222-222222222211', 'Hola Valeria, acabo de hacer el pedido de chocotejas y chifles. ¿Nos vemos a las 11 en la Explanada?', TRUE, NOW() - INTERVAL '6 days'),
    ('66666666-6666-6666-6666-666666666601', '22222222-2222-2222-2222-222222222203', '¡Hola Marco! Perfecto, ya confirmé tu Yape. A las 11:00 en punto estoy cerca de las bancas del comedor.', TRUE, NOW() - INTERVAL '5 days 23 hours'),
    ('66666666-6666-6666-6666-666666666601', '22222222-2222-2222-2222-222222222211', 'Buenísimas las chocotejas, muchas gracias.', TRUE, NOW() - INTERVAL '5 days 21 hours'),

    -- Conversacion 2: Sebastian <-> Diego (Tech & Apuntes UNP)
    ('66666666-6666-6666-6666-666666666602', '22222222-2222-2222-2222-222222222213', 'Hola Diego, ¿el soporte de aluminio aguanta una laptop gamer de 15.6 pulgadas?', TRUE, NOW() - INTERVAL '1 day 2 hours'),
    ('66666666-6666-6666-6666-666666666602', '22222222-2222-2222-2222-222222222205', 'Sí Sebastián, soporta hasta 17 pulgadas sin problema. Ya salí con tu pedido rumbo a Urb. Miraflores.', FALSE, NOW() - INTERVAL '3 hours'),

    -- Conversacion 3: Camila <-> Fiorella (Pima Studio Piura)
    ('66666666-6666-6666-6666-666666666603', '22222222-2222-2222-2222-222222222214', 'Hola Fiorella, ¿tienes el polo oversize en talla M color arena?', TRUE, NOW() - INTERVAL '19 hours'),
    ('66666666-6666-6666-6666-666666666603', '22222222-2222-2222-2222-222222222206', '¡Hola Camila! Sí me queda en M arena. Ya confirmé tu orden, mañana a las 4 p.m. en Open Plaza Castilla.', FALSE, NOW() - INTERVAL '10 hours'),

    -- Conversacion 4: Andrea <-> Diego (Consulta previa de servicio)
    ('66666666-6666-6666-6666-666666666604', '22222222-2222-2222-2222-222222222216', 'Hola, ¿cuánto demora el mantenimiento preventivo con cambio de pasta térmica?', FALSE, NOW() - INTERVAL '45 minutes');
