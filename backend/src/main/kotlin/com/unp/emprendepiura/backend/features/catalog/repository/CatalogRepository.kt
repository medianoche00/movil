package com.unp.emprendepiura.backend.features.catalog.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.features.catalog.dto.CategoriaDto
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import java.sql.ResultSet

class CatalogRepository(private val db: DatabaseFactory) {

    suspend fun getActiveCategories(): List<CategoriaDto> = db.dbQuery { conn ->
        val sql = """
            SELECT id, nombre, icono, orden, activa
            FROM public.categorias
            WHERE activa = TRUE
            ORDER BY orden ASC, nombre ASC
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs -> rs.mapRows { it.toCategoriaDto() } }
        }
    }

    suspend fun getApprovedStores(): List<EmprendimientoDto> = db.dbQuery { conn ->
        val sql = """
            SELECT id, usuario_id, nombre_tienda, descripcion, categoria_principal,
                   zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
                   qr_pago_url, logo_url, estado, motivo_revision, creado_en
            FROM public.emprendimientos
            WHERE estado = 'APROBADO'
            ORDER BY creado_en DESC
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs -> rs.mapRows { it.toEmprendimientoDto() } }
        }
    }

    suspend fun getStoreById(storeId: String): EmprendimientoDto? = db.dbQuery { conn ->
        val sql = """
            SELECT id, usuario_id, nombre_tienda, descripcion, categoria_principal,
                   zona_piura, punto_encuentro_habitual, telefono_contacto, numero_yape_plin,
                   qr_pago_url, logo_url, estado, motivo_revision, creado_en
            FROM public.emprendimientos
            WHERE id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toEmprendimientoDto() else null }
        }
    }

    suspend fun getActiveProducts(
        categoryId: String? = null,
        zone: String? = null,
        query: String? = null
    ): List<ProductoDto> = db.dbQuery { conn ->
        val sql = buildString {
            append(
                """
                SELECT p.id, p.emprendimiento_id, p.categoria_id, p.titulo, p.descripcion,
                       p.precio, p.stock, p.zona_piura, p.imagen_url, p.estado, p.destacado,
                       e.nombre_tienda, c.nombre AS nombre_categoria
                FROM public.productos p
                JOIN public.emprendimientos e ON e.id = p.emprendimiento_id
                JOIN public.categorias c ON c.id = p.categoria_id
                WHERE p.estado = 'ACTIVO'
                  AND e.estado = 'APROBADO'
                """.trimIndent()
            )
            if (!categoryId.isNullOrBlank()) append(" AND p.categoria_id = ?")
            if (!zone.isNullOrBlank()) append(" AND LOWER(p.zona_piura) = LOWER(?)")
            if (!query.isNullOrBlank()) {
                append(" AND (LOWER(p.titulo) LIKE LOWER(?) OR LOWER(p.descripcion) LIKE LOWER(?) OR LOWER(e.nombre_tienda) LIKE LOWER(?))")
            }
            append(" ORDER BY p.destacado DESC, p.creado_en DESC")
        }

        conn.prepareStatement(sql).use { stmt ->
            var idx = 1
            if (!categoryId.isNullOrBlank()) stmt.setObject(idx++, categoryId.toUuidOrThrow("categoria_id"))
            if (!zone.isNullOrBlank()) stmt.setString(idx++, zone.trim())
            if (!query.isNullOrBlank()) {
                val pattern = "%${query.trim()}%"
                stmt.setString(idx++, pattern)
                stmt.setString(idx++, pattern)
                stmt.setString(idx++, pattern)
            }
            stmt.executeQuery().use { rs -> rs.mapRows { it.toProductoDto() } }
        }
    }

    suspend fun getProductById(productId: String): ProductoDto? = db.dbQuery { conn ->
        val sql = """
            SELECT p.id, p.emprendimiento_id, p.categoria_id, p.titulo, p.descripcion,
                   p.precio, p.stock, p.zona_piura, p.imagen_url, p.estado, p.destacado,
                   e.nombre_tienda, c.nombre AS nombre_categoria
            FROM public.productos p
            JOIN public.emprendimientos e ON e.id = p.emprendimiento_id
            JOIN public.categorias c ON c.id = p.categoria_id
            WHERE p.id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, productId.toUuidOrThrow("producto_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toProductoDto() else null }
        }
    }

    private fun ResultSet.toCategoriaDto() = CategoriaDto(
        id = getString("id"),
        nombre = getString("nombre"),
        icono = getString("icono"),
        orden = getInt("orden"),
        activa = getBoolean("activa")
    )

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
