package com.unp.emprendepiura.backend.features.auth.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.features.auth.dto.BiometricUpdateRequest
import com.unp.emprendepiura.backend.features.auth.dto.RegisterRequest
import com.unp.emprendepiura.backend.features.auth.dto.UsuarioDto
import java.sql.ResultSet

data class UsuarioAuthRecord(
    val usuario: UsuarioDto,
    val passwordHash: String
)

class UsuarioRepository(private val db: DatabaseFactory) {

    suspend fun findByDniWithHash(dni: String): UsuarioAuthRecord? = db.dbQuery { conn ->
        val sql = """
            SELECT id, dni, nombre, correo, telefono, password_hash, rol,
                   zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
            FROM public.usuarios
            WHERE dni = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, dni.trim())
            stmt.executeQuery().use { rs ->
                if (rs.next()) UsuarioAuthRecord(rs.toUsuarioDto(), rs.getString("password_hash")) else null
            }
        }
    }

    suspend fun findById(userId: String): UsuarioDto? = db.dbQuery { conn ->
        val sql = """
            SELECT id, dni, nombre, correo, telefono, rol,
                   zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
            FROM public.usuarios
            WHERE id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, userId.toUuidOrThrow("usuario_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toUsuarioDto() else null }
        }
    }

    suspend fun existsByDni(dni: String): Boolean = db.dbQuery { conn ->
        conn.prepareStatement("SELECT 1 FROM public.usuarios WHERE dni = ?").use { stmt ->
            stmt.setString(1, dni.trim())
            stmt.executeQuery().use { rs -> rs.next() }
        }
    }

    suspend fun listActiveBiometricProfiles(): List<UsuarioDto> = db.dbQuery { conn ->
        val sql = """
            SELECT id, dni, nombre, correo, telefono, rol,
                   zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
            FROM public.usuarios
            WHERE activo = TRUE
            ORDER BY nombre ASC
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs -> rs.mapRows { it.toUsuarioDto() } }
        }
    }

    suspend fun create(request: RegisterRequest, passwordHash: String): UsuarioDto = db.dbQuery { conn ->
        val sql = """
            INSERT INTO public.usuarios (
                dni, nombre, correo, telefono, password_hash,
                zona_piura, huella, imagen_facial, vector_facial, avatar_url
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, dni, nombre, correo, telefono, rol,
                      zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, request.dni.trim())
            stmt.setString(2, request.nombre.trim())
            stmt.setString(3, request.correo.trim().lowercase())
            stmt.setString(4, request.telefono.trim())
            stmt.setString(5, passwordHash)
            stmt.setString(6, request.zonaPiura.trim())
            stmt.setString(7, request.huella)
            stmt.setString(8, request.imagenFacial)
            stmt.setString(9, request.vectorFacial)
            stmt.setString(10, request.avatarUrl)
            stmt.executeQuery().use { rs ->
                rs.next()
                rs.toUsuarioDto()
            }
        }
    }

    suspend fun updateBiometrics(userId: String, req: BiometricUpdateRequest): UsuarioDto? = db.dbQuery { conn ->
        val sql = """
            UPDATE public.usuarios
            SET huella        = COALESCE(?, huella),
                imagen_facial = COALESCE(?, imagen_facial),
                vector_facial = COALESCE(?, vector_facial),
                avatar_url    = COALESCE(?, avatar_url)
            WHERE id = ?
            RETURNING id, dni, nombre, correo, telefono, rol,
                      zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setString(1, req.huella)
            stmt.setString(2, req.imagenFacial)
            stmt.setString(3, req.vectorFacial)
            stmt.setString(4, req.avatarUrl)
            stmt.setObject(5, userId.toUuidOrThrow("usuario_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toUsuarioDto() else null }
        }
    }

    suspend fun upsertByDni(req: com.unp.emprendepiura.backend.features.auth.dto.UsuarioUpsertRequest): UsuarioDto =
        db.dbQuery { conn ->
            val sql = """
                INSERT INTO public.usuarios (
                    dni, nombre, correo, telefono, password_hash,
                    zona_piura, huella, imagen_facial, vector_facial, avatar_url
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (dni) DO UPDATE SET
                    nombre        = EXCLUDED.nombre,
                    correo        = EXCLUDED.correo,
                    telefono      = EXCLUDED.telefono,
                    password_hash = CASE WHEN EXCLUDED.password_hash <> '' THEN EXCLUDED.password_hash ELSE public.usuarios.password_hash END,
                    zona_piura    = EXCLUDED.zona_piura,
                    huella        = EXCLUDED.huella,
                    imagen_facial = EXCLUDED.imagen_facial,
                    vector_facial = EXCLUDED.vector_facial,
                    avatar_url    = EXCLUDED.avatar_url
                RETURNING id, dni, nombre, correo, telefono, rol,
                          zona_piura, huella, imagen_facial, vector_facial, avatar_url, activo, creado_en
            """.trimIndent()
            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, req.dni.trim())
                stmt.setString(2, req.nombre.trim())
                stmt.setString(3, req.correo.trim().lowercase())
                stmt.setString(4, req.telefono.trim())
                stmt.setString(5, req.passwordHash)
                stmt.setString(6, req.zonaPiura.trim())
                stmt.setString(7, req.huella)
                stmt.setString(8, req.imagenFacial)
                stmt.setString(9, req.vectorFacial)
                stmt.setString(10, req.avatarUrl)
                stmt.executeQuery().use { rs ->
                    rs.next()
                    rs.toUsuarioDto()
                }
            }
        }

    private fun ResultSet.toUsuarioDto() = UsuarioDto(
        id = getString("id"),
        dni = getString("dni"),
        nombre = getString("nombre"),
        correo = getString("correo"),
        telefono = getString("telefono").orEmpty(),
        rol = getString("rol"),
        zonaPiura = getString("zona_piura"),
        huella = getString("huella").orEmpty(),
        imagenFacial = getString("imagen_facial").orEmpty(),
        vectorFacial = getString("vector_facial").orEmpty(),
        avatarUrl = getString("avatar_url"),
        activo = getBoolean("activo"),
        creadoEn = getIsoTimestamp("creado_en")
    )
}
