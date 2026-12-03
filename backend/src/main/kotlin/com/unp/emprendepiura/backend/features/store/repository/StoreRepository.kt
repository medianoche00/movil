package com.unp.emprendepiura.backend.features.store.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import com.unp.emprendepiura.backend.features.store.dto.ProductUpsertRequest
import com.unp.emprendepiura.backend.features.store.dto.StoreUpsertRequest
import java.sql.ResultSet

class StoreRepository(private val db: DatabaseFactory) {

    suspend fun findByOwnerId(userId: String): EmprendimientoDto? = db.dbQuery { conn ->
        val sql = """
            SELECT id, usuario_id, nombre_tienda, descripcion, categoria_principal,
                   zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
                   qr_pago_url, logo_url, estado, motivo_revision, creado_en
            FROM public.emprendimientos
            WHERE usuario_id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, userId.toUuidOrThrow("usuario_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toEmprendimientoDto() else null }
        }
    }

    suspend fun upsertStore(userId: String, req: StoreUpsertRequest): EmprendimientoDto = db.dbQuery { conn ->
        val sql = """
            INSERT INTO public.emprendimientos (
                usuario_id, nombre_tienda, descripcion, categoria_principal,
                zona_piura, punto_encuentro_habitual, telefono_contacto,
                numero_yape_plin, qr_pago_url, logo_url, estado, motivo_revision
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDIENTE', '')
            ON CONFLICT (usuario_id) DO UPDATE SET
                nombre_tienda            = EXCLUDED.nombre_tienda,
                descripcion              = EXCLUDED.descripcion,
                categoria_principal      = EXCLUDED.categoria_principal,
                zona_piura               = EXCLUDED.zona_piura,
                punto_encuentro_habitual = EXCLUDED.punto_encuentro_habitual,
                telefono_contacto        = EXCLUDED.telefono_contacto,
                numero_yape_plin         = EXCLUDED.numero_yape_plin,
                qr_pago_url              = COALESCE(EXCLUDED.qr_pago_url, public.emprendimientos.qr_pago_url),
                logo_url                 = COALESCE(EXCLUDED.logo_url, public.emprendimientos.logo_url),
                actualizado_en           = NOW()
            RETURNING id, usuario_id, nombre_tienda, descripcion, categoria_principal,
                      zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
                      qr_pago_url, logo_url, estado, motivo_revision, creado_en
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, userId.toUuidOrThrow("usuario_id"))
            stmt.setString(2, req.nombreTienda.trim())
            stmt.setString(3, req.descripcion.trim())
            stmt.setString(4, req.categoriaPrincipal.trim())
            stmt.setString(5, req.zonaPiura.trim())
            stmt.setString(6, req.puntoEncuentroHabitual.trim())
            stmt.setString(7, req.telefonoContacto.trim())
            stmt.setString(8, req.numeroYapePlin.trim())
            stmt.setString(9, req.qrPagoUrl)
            stmt.setString(10, req.logoUrl)
            stmt.executeQuery().use { rs ->
                rs.next()
                rs.toEmprendimientoDto()
            }
        }
    }

    suspend fun deletePendingStore(userId: String): Boolean = db.dbQuery { conn ->
        val sql = "DELETE FROM public.emprendimientos WHERE usuario_id = ? AND estado = 'PENDIENTE'"
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, userId.toUuidOrThrow("usuario_id"))
            stmt.executeUpdate() > 0
        }
    }

    suspend fun listProductsByStore(storeId: String): List<ProductoDto> = db.dbQuery { conn ->
        val sql = """
            SELECT p.id, p.emprendimiento_id, p.categoria_id, p.titulo, p.descripcion,
                   p.precio, p.stock, p.zona_piura, p.imagen_url, p.estado, p.destacado,
                   e.nombre_tienda, c.nombre AS nombre_categoria
            FROM public.productos p
            JOIN public.emprendimientos e ON e.id = p.emprendimiento_id
            JOIN public.categorias c ON c.id = p.categoria_id
            WHERE p.emprendimiento_id = ?
            ORDER BY p.creado_en DESC
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.executeQuery().use { rs -> rs.mapRows { it.toProductoDto() } }
        }
    }

    suspend fun createProduct(storeId: String, req: ProductUpsertRequest): ProductoDto = db.dbQuery { conn ->
        val sql = """
            WITH inserted AS (
                INSERT INTO public.productos (
                    emprendimiento_id, categoria_id, titulo, descripcion,
                    precio, stock, zona_piura, imagen_url, estado, destacado
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING *
            )
            SELECT i.id, i.emprendimiento_id, i.categoria_id, i.titulo, i.descripcion,
                   i.precio, i.stock, i.zona_piura, i.imagen_url, i.estado, i.destacado,
                   e.nombre_tienda, c.nombre AS nombre_categoria
            FROM inserted i
            JOIN public.emprendimientos e ON e.id = i.emprendimiento_id
            JOIN public.categorias c ON c.id = i.categoria_id
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.setObject(2, req.categoriaId.toUuidOrThrow("categoria_id"))
            stmt.setString(3, req.titulo.trim())
            stmt.setString(4, req.descripcion.trim())
            stmt.setBigDecimal(5, req.precio.toBigDecimal())
            stmt.setInt(6, req.stock)
            stmt.setString(7, req.zonaPiura.trim())
            stmt.setString(8, req.imagenUrl)
            stmt.setString(9, req.estado)
            stmt.setBoolean(10, req.destacado)
            stmt.executeQuery().use { rs ->
                rs.next()
                rs.toProductoDto()
            }
        }
    }

    suspend fun updateProduct(storeId: String, productId: String, req: ProductUpsertRequest): ProductoDto? =
        db.dbQuery { conn ->
            val sql = """
                WITH updated AS (
                    UPDATE public.productos
                    SET categoria_id = ?,
                        titulo       = ?,
                        descripcion  = ?,
                        precio       = ?,
                        stock        = ?,
                        zona_piura   = ?,
                        imagen_url   = COALESCE(?, imagen_url),
                        estado       = ?,
                        destacado    = ?
                    WHERE id = ? AND emprendimiento_id = ?
                    RETURNING *
                )
                SELECT u.id, u.emprendimiento_id, u.categoria_id, u.titulo, u.descripcion,
                       u.precio, u.stock, u.zona_piura, u.imagen_url, u.estado, u.destacado,
                       e.nombre_tienda, c.nombre AS nombre_categoria
                FROM updated u
                JOIN public.emprendimientos e ON e.id = u.emprendimiento_id
                JOIN public.categorias c ON c.id = u.categoria_id
            """.trimIndent()
            conn.prepareStatement(sql).use { stmt ->
                stmt.setObject(1, req.categoriaId.toUuidOrThrow("categoria_id"))
                stmt.setString(2, req.titulo.trim())
                stmt.setString(3, req.descripcion.trim())
                stmt.setBigDecimal(4, req.precio.toBigDecimal())
                stmt.setInt(5, req.stock)
                stmt.setString(6, req.zonaPiura.trim())
                stmt.setString(7, req.imagenUrl)
                stmt.setString(8, req.estado)
                stmt.setBoolean(9, req.destacado)
                stmt.setObject(10, productId.toUuidOrThrow("producto_id"))
                stmt.setObject(11, storeId.toUuidOrThrow("emprendimiento_id"))
                stmt.executeQuery().use { rs -> if (rs.next()) rs.toProductoDto() else null }
            }
        }

    suspend fun updateProductStatus(storeId: String, productId: String, status: String): Boolean = db.dbQuery { conn ->
        val sql = "UPDATE public.productos SET estado = ? WHERE id = ? AND emprendimiento_id = ?"
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, status)
            stmt.setObject(2, productId.toUuidOrThrow("producto_id"))
            stmt.setObject(3, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.executeUpdate() > 0
        }
    }

    private fun ResultSet.toEmprendimientoDto() = EmprendimientoDto(
        id = getString("id"),
        usuarioId = getString("usuario_id"),
        nombreTienda = getString("nombre_tienda"),
        descripcion = getString("descripcion").orEmpty(),
        categoriaPrincipal = getString("categoria_principal"),
        zonaPiura = getString("zona_piura"),
        puntoEncuentroHabitual = getString("punto_encuentro_habitual"),
        telefonoContacto = getString("telefono_contacto"),
        numeroYapePlin = getString("numero_yape_plin").orEmpty(),
        qrPagoUrl = getString("qr_pago_url"),
        logoUrl = getString("logo_url"),
        estado = getString("estado"),
        motivoRevision = getString("motivo_revision").orEmpty(),
        creadoEn = getIsoTimestamp("creado_en")
    )

    private fun ResultSet.toProductoDto() = ProductoDto(
        id = getString("id"),
        emprendimientoId = getString("emprendimiento_id"),
        categoriaId = getString("categoria_id"),
        titulo = getString("titulo"),
        descripcion = getString("descripcion").orEmpty(),
        precio = getDouble("precio"),
        stock = getInt("stock"),
        zonaPiura = getString("zona_piura"),
        imagenUrl = getString("imagen_url"),
        estado = getString("estado"),
        destacado = getBoolean("destacado"),
        nombreTienda = getString("nombre_tienda").orEmpty(),
        nombreCategoria = getString("nombre_categoria").orEmpty()
    )
}
