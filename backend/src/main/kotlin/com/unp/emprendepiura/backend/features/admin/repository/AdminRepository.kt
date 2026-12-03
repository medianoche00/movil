package com.unp.emprendepiura.backend.features.admin.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.getNullableIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.features.admin.dto.AdminSnapshotDto
import com.unp.emprendepiura.backend.features.admin.dto.CreateCategoryRequest
import com.unp.emprendepiura.backend.features.auth.dto.UsuarioDto
import com.unp.emprendepiura.backend.features.catalog.dto.CategoriaDto
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import com.unp.emprendepiura.backend.features.orders.dto.OrdenDto

class AdminRepository(private val db: DatabaseFactory) {

    suspend fun getFullSnapshot(): AdminSnapshotDto = db.dbQuery { conn ->
        val usuarios = conn.prepareStatement(
            """
            SELECT id, dni, nombre, correo, telefono, rol, zona_piura,
                   huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
            FROM public.usuarios ORDER BY creado_en DESC
            """.trimIndent()
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    UsuarioDto(
                        id = it.getString("id"),
                        dni = it.getString("dni"),
                        nombre = it.getString("nombre"),
                        correo = it.getString("correo"),
                        telefono = it.getString("telefono").orEmpty(),
                        rol = it.getString("rol"),
                        zonaPiura = it.getString("zona_piura"),
                        huella = it.getString("huella").orEmpty(),
                        imagenFacial = it.getString("imagen_facial").orEmpty(),
                        vectorFacial = it.getString("vector_facial").orEmpty(),
                        avatarUrl = it.getString("avatar_url"),
                        activo = it.getBoolean("activo"),
                        creadoEn = it.getIsoTimestamp("creado_en")
                    )
                }
            }
        }

        val emprendimientos = conn.prepareStatement(
            """
            SELECT id, usuario_id, nombre_tienda, descripcion, categoria_principal,
                   zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
                   qr_pago_url, logo_url, estado, motivo_revision, creado_en
            FROM public.emprendimientos ORDER BY creado_en DESC
            """.trimIndent()
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    EmprendimientoDto(
                        id = it.getString("id"),
                        usuarioId = it.getString("usuario_id"),
                        nombreTienda = it.getString("nombre_tienda"),
                        descripcion = it.getString("descripcion").orEmpty(),
                        categoriaPrincipal = it.getString("categoria_principal"),
                        zonaPiura = it.getString("zona_piura"),
                        puntoEncuentroHabitual = it.getString("punto_encuentro_habitual"),
                        telefonoContacto = it.getString("telefono_contacto"),
                        numeroYapePlin = it.getString("numero_yape_plin").orEmpty(),
                        qrPagoUrl = it.getString("qr_pago_url"),
                        logoUrl = it.getString("logo_url"),
                        estado = it.getString("estado"),
                        motivoRevision = it.getString("motivo_revision").orEmpty(),
                        creadoEn = it.getIsoTimestamp("creado_en")
                    )
                }
            }
        }

        val categorias = conn.prepareStatement(
            "SELECT id, nombre, icono, orden, activa FROM public.categorias ORDER BY orden ASC, nombre ASC"
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    CategoriaDto(
                        id = it.getString("id"),
                        nombre = it.getString("nombre"),
                        icono = it.getString("icono"),
                        orden = it.getInt("orden"),
                        activa = it.getBoolean("activa")
                    )
                }
            }
        }

        val productos = conn.prepareStatement(
            """
            SELECT p.id, p.emprendimiento_id, p.categoria_id, p.titulo, p.descripcion,
                   p.precio, p.stock, p.zona_piura, p.imagen_url, p.estado, p.destacado,
                   e.nombre_tienda, c.nombre AS nombre_categoria
            FROM public.productos p
            JOIN public.emprendimientos e ON e.id = p.emprendimiento_id
            JOIN public.categorias c ON c.id = p.categoria_id
            ORDER BY p.creado_en DESC
            """.trimIndent()
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    ProductoDto(
                        id = it.getString("id"),
                        emprendimientoId = it.getString("emprendimiento_id"),
                        categoriaId = it.getString("categoria_id"),
                        titulo = it.getString("titulo"),
                        descripcion = it.getString("descripcion").orEmpty(),
                        precio = it.getDouble("precio"),
                        stock = it.getInt("stock"),
                        zonaPiura = it.getString("zona_piura"),
                        imagenUrl = it.getString("imagen_url"),
                        estado = it.getString("estado"),
                        destacado = it.getBoolean("destacado"),
                        nombreTienda = it.getString("nombre_tienda").orEmpty(),
                        nombreCategoria = it.getString("nombre_categoria").orEmpty()
                    )
                }
            }
        }

        val ordenes = conn.prepareStatement(
            """
            SELECT o.*, e.nombre_tienda, u.nombre AS nombre_comprador
            FROM public.ordenes o
            JOIN public.emprendimientos e ON e.id = o.emprendimiento_id
            JOIN public.usuarios u ON u.id = o.comprador_id
            ORDER BY o.creado_en DESC
            """.trimIndent()
        ).use { stmt ->
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    OrdenDto(
                        id = it.getString("id"),
                        codigoOrden = it.getString("codigo_orden"),
                        compradorId = it.getString("comprador_id"),
                        emprendimientoId = it.getString("emprendimiento_id"),
                        tipoEntrega = it.getString("tipo_entrega"),
                        direccionOPunto = it.getString("direccion_o_punto"),
                        metodoPago = it.getString("metodo_pago"),
                        comprobanteUrl = it.getString("comprobante_url"),
                        codigoOperacion = it.getString("codigo_operacion").orEmpty(),
                        total = it.getDouble("total"),
                        estado = it.getString("estado"),
                        notasComprador = it.getString("notas_comprador").orEmpty(),
                        motivoCierre = it.getString("motivo_cierre").orEmpty(),
                        resueltoPor = it.getString("resuelto_por").orEmpty(),
                        creadoEn = it.getIsoTimestamp("creado_en"),
                        actualizadoEn = it.getNullableIsoTimestamp("actualizado_en"),
                        entregadoEn = it.getNullableIsoTimestamp("entregado_en"),
                        canceladoEn = it.getNullableIsoTimestamp("cancelado_en"),
                        nombreTienda = it.getString("nombre_tienda").orEmpty(),
                        nombreComprador = it.getString("nombre_comprador").orEmpty()
                    )
                }
            }
        }

        AdminSnapshotDto(usuarios, emprendimientos, categorias, productos, ordenes)
    }

    suspend fun setUserActive(userId: String, active: Boolean): Boolean = db.dbQuery { conn ->
        conn.prepareStatement("UPDATE public.usuarios SET activo = ? WHERE id = ?").use { stmt ->
            stmt.setBoolean(1, active)
            stmt.setObject(2, userId.toUuidOrThrow("usuario_id"))
            stmt.executeUpdate() > 0
        }
    }

    suspend fun resolveStore(storeId: String, status: String, reason: String): Boolean = db.dbQuery { conn ->
        val sql = """
            UPDATE public.emprendimientos
            SET estado = ?, motivo_revision = ?, actualizado_en = NOW()
            WHERE id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, status)
            stmt.setString(2, reason.trim())
            stmt.setObject(3, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.executeUpdate() > 0
        }
    }

    suspend fun createCategory(req: CreateCategoryRequest): CategoriaDto = db.dbQuery { conn ->
        val sql = """
            INSERT INTO public.categorias (nombre, icono, orden, activa)
            VALUES (?, ?, ?, TRUE)
            RETURNING id, nombre, icono, orden, activa
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, req.nombre.trim())
            stmt.setString(2, req.icono.trim().ifBlank { "category" })
            stmt.setInt(3, req.orden)
            stmt.executeQuery().use { rs ->
                rs.next()
                CategoriaDto(
                    id = rs.getString("id"),
                    nombre = rs.getString("nombre"),
                    icono = rs.getString("icono"),
                    orden = rs.getInt("orden"),
                    activa = rs.getBoolean("activa")
                )
            }
        }
    }

    suspend fun setCategoryActive(categoryId: String, active: Boolean): Boolean = db.dbQuery { conn ->
        conn.prepareStatement("UPDATE public.categorias SET activa = ? WHERE id = ?").use { stmt ->
            stmt.setBoolean(1, active)
            stmt.setObject(2, categoryId.toUuidOrThrow("categoria_id"))
            stmt.executeUpdate() > 0
        }
    }

    suspend fun moderateProduct(productId: String, status: String): Boolean = db.dbQuery { conn ->
        conn.prepareStatement("UPDATE public.productos SET estado = ? WHERE id = ?").use { stmt ->
            stmt.setString(1, status)
            stmt.setObject(2, productId.toUuidOrThrow("producto_id"))
            stmt.executeUpdate() > 0
        }
    }
}
