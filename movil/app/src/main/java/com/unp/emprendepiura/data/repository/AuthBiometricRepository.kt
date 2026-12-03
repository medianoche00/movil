package com.unp.emprendepiura.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.data.dto.UsuarioRowDto
import com.unp.emprendepiura.data.dto.UsuarioUpsertDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.Usuario
import com.unp.emprendepiura.features.auth.biometric.FaceAnalyzerUtil
import com.unp.emprendepiura.features.auth.biometric.FaceComparisonEngine
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URL

/*
 * Archivo: AuthBiometricRepository.kt
 * Proposito: Repositorio unificado de autenticacion biometrica y usuarios del Marketplace
 *            contra el backend Kotlin/Ktor en AWS EC2 + cache local sincronizada.
 */
class AuthBiometricRepository {

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class LoginRequestDto(val dni: String, val password: String)

    @Serializable
    private data class BiometricLoginRequestDto(val dni: String)

    @Serializable
    private data class AuthResponseDto(val token: String, val usuario: UsuarioRowDto)

    @Serializable
    private data class DniExistsResponseDto(val dni: String, val existe: Boolean)

    @Serializable
    private data class VectorPatchDto(
        @SerialName("vector_facial")
        val vectorFacial: String
    )

    companion object {
        private const val PREFS_NAME = "emprendepiura_auth_store"
        private const val KEY_LAST_DNI = "last_enrolled_dni"
    }

    suspend fun loginConContrasena(context: Context, dni: String, password: String): Usuario {
        val cleanDni = dni.trim()
        val auth = ApiClient.http.post("api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequestDto(dni = cleanDni, password = password))
        }.bodyOrThrow<AuthResponseDto>()

        ApiClient.authToken = auth.token
        val usuario = asegurarDescriptorActualizado(context, auth.usuario.toDomain())
        guardarEnRespaldoLocal(context, usuario)
        return usuario
    }

    suspend fun iniciarSesionBiometrica(context: Context?, dni: String): Usuario {
        val cleanDni = dni.trim()
        val auth = ApiClient.http.post("api/v1/auth/biometric-login") {
            contentType(ContentType.Application.Json)
            setBody(BiometricLoginRequestDto(dni = cleanDni))
        }.bodyOrThrow<AuthResponseDto>()

        ApiClient.authToken = auth.token
        val base = auth.usuario.toDomain()
        if (context == null) return base
        val usuario = asegurarDescriptorActualizado(context, base)
        guardarEnRespaldoLocal(context, usuario)
        return usuario
    }

    suspend fun getAll(context: Context): List<Usuario> {
        val remoto = runCatching {
            ApiClient.http.get("api/v1/auth/biometric-profiles")
                .bodyOrThrow<List<UsuarioRowDto>>()
                .map { it.toDomain() }
        }

        if (remoto.isSuccess) {
            val lista = remoto.getOrThrow()
            sincronizarRespaldoLocal(context, lista)
            return lista.map { asegurarDescriptorActualizado(context, it) }
        }

        return leerTodosDeRespaldoLocal(context).map { asegurarDescriptorActualizado(context, it) }
    }

    suspend fun existeDni(context: Context, dni: String): Boolean {
        val cleanDni = dni.trim()
        if (cleanDni.length != 8) return false
        val remoto = runCatching {
            ApiClient.http.get("api/v1/auth/exists/$cleanDni")
                .bodyOrThrow<DniExistsResponseDto>()
                .existe
        }
        if (remoto.isSuccess) return remoto.getOrThrow()
        return leerDeRespaldoLocal(context, cleanDni) != null
    }

    suspend fun getByDni(context: Context, dni: String): Usuario? {
        val cleanDni = dni.trim()
        val remoto = runCatching {
            val response = ApiClient.http.get("api/v1/auth/by-dni/$cleanDni")
            if (response.status == HttpStatusCode.NoContent) {
                null
            } else {
                response.bodyOrThrow<UsuarioRowDto>().toDomain()
            }
        }

        if (remoto.isSuccess) {
            val user = remoto.getOrThrow()
            if (user != null) {
                val actualizado = asegurarDescriptorActualizado(context, user)
                guardarEnRespaldoLocal(context, actualizado)
                return actualizado
            } else {
                eliminarDeRespaldoLocal(context, cleanDni)
                return null
            }
        }

        return leerDeRespaldoLocal(context, cleanDni)?.let {
            asegurarDescriptorActualizado(context, it)
        }
    }

    suspend fun insertOrUpdate(context: Context, data: UsuarioUpsertDto): Usuario {
        val cleanDni = data.dni.trim()
        val payload = data.copy(dni = cleanDni)

        val auth = runCatching {
            ApiClient.http.post("api/v1/auth/upsert") {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }.bodyOrThrow<AuthResponseDto>()
        }.getOrElse { error ->
            val msg = error.message.orEmpty().lowercase()
            if (msg.contains("usuarios_correo_key") || msg.contains("correo")) {
                throw IllegalStateException("DUPLICATE_EMAIL")
            }
            if (msg.contains("duplicate") || msg.contains("23505") || msg.contains("dni")) {
                throw IllegalStateException("DUPLICATE_DNI")
            }
            throw error
        }

        ApiClient.authToken = auth.token
        val guardado = auth.usuario.toDomain()
        guardarEnRespaldoLocal(context, guardado)
        return guardado
    }

    suspend fun uploadFacePhoto(context: Context, dni: String, imageBytes: ByteArray): String {
        val cleanDni = dni.trim()
        val localDir = File(context.filesDir, "rostros").apply { mkdirs() }
        val localFile = File(localDir, "${cleanDni}_rostro.jpg")
        runCatching { localFile.writeBytes(imageBytes) }

        val timestamp = System.currentTimeMillis()
        val urlRemota = runCatching {
            val uploaded = ApiClient.uploadMedia(
                folder = "rostros",
                fileName = "${cleanDni}_rostro.jpg",
                bytes = imageBytes,
                contentType = "image/jpeg"
            )
            "$uploaded?v=$timestamp"
        }.getOrNull()

        return if (!urlRemota.isNullOrBlank()) urlRemota else "${localFile.absolutePath}?v=$timestamp"
    }

    fun limpiarUltimoDniRecordado(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_LAST_DNI).apply()
    }

    private fun eliminarDeRespaldoLocal(context: Context, dni: String) {
        val cleanDni = dni.trim()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().remove("dni_$cleanDni")
        if (prefs.getString(KEY_LAST_DNI, null) == cleanDni) {
            editor.remove(KEY_LAST_DNI)
        }
        editor.apply()
    }

    private fun sincronizarRespaldoLocal(context: Context, remotos: List<Usuario>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val dnisRemotos = remotos.map { it.dni }.toSet()

        prefs.all.keys.filter { it.startsWith("dni_") }.forEach { key ->
            if (key.removePrefix("dni_") !in dnisRemotos) editor.remove(key)
        }

        val ultimoDni = prefs.getString(KEY_LAST_DNI, null)
        if (ultimoDni != null && ultimoDni !in dnisRemotos) editor.remove(KEY_LAST_DNI)

        remotos.forEach { usuario ->
            editor.putString("dni_${usuario.dni}", json.encodeToString(usuario.toRowDto()))
        }
        editor.apply()
    }

    private suspend fun asegurarDescriptorActualizado(context: Context, usuario: Usuario): Usuario {
        if (usuario.vectorFacial.isBlank() || FaceComparisonEngine.esDescriptorCompleto(usuario.vectorFacial)) {
            return usuario
        }
        val ruta = usuario.imagenFacial.trim()
        if (ruta.isBlank()) return usuario

        val bitmap = runCatching {
            val rutaSinQuery = ruta.substringBefore("?")
            val localCandidate = File(context.filesDir, "rostros/${usuario.dni}_rostro.jpg")
            when {
                ruta.startsWith("http", ignoreCase = true) -> URL(ruta).openStream().use {
                    BitmapFactory.decodeStream(it)
                }
                File(rutaSinQuery).exists() -> BitmapFactory.decodeFile(rutaSinQuery)
                localCandidate.exists() -> BitmapFactory.decodeFile(localCandidate.absolutePath)
                else -> null
            }
        }.getOrNull() ?: return usuario

        val nuevoVector = FaceAnalyzerUtil.extraerVectorDesdeBitmap(context, bitmap) ?: return usuario
        val actualizado = usuario.copy(vectorFacial = nuevoVector)
        guardarEnRespaldoLocal(context, actualizado)

        if (!ApiClient.authToken.isNullOrBlank()) {
            runCatching {
                ApiClient.http.patch("api/v1/auth/me/biometrics") {
                    contentType(ContentType.Application.Json)
                    setBody(VectorPatchDto(vectorFacial = nuevoVector))
                }
            }
        }
        return actualizado
    }

    private fun guardarEnRespaldoLocal(context: Context, usuario: Usuario) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("dni_${usuario.dni}", json.encodeToString(usuario.toRowDto())).apply()
    }

    private fun leerDeRespaldoLocal(context: Context, dni: String): Usuario? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("dni_$dni", null) ?: return null
        return runCatching { json.decodeFromString<UsuarioRowDto>(raw).toDomain() }.getOrNull()
    }

    private fun leerTodosDeRespaldoLocal(context: Context): List<Usuario> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.entries
            .filter { it.key.startsWith("dni_") }
            .mapNotNull { entry ->
                val raw = entry.value as? String ?: return@mapNotNull null
                runCatching { json.decodeFromString<UsuarioRowDto>(raw).toDomain() }.getOrNull()
            }
    }

    private fun Usuario.toRowDto() = UsuarioRowDto(
        id = id,
        dni = dni,
        nombre = nombre,
        correo = correo,
        telefono = telefono,
        passwordHash = passwordHash,
        rol = rol.name,
        zonaPiura = zonaPiura,
        huella = huella,
        imagenFacial = imagenFacial,
        vectorFacial = vectorFacial,
        avatarUrl = avatarUrl,
        activo = activo
    )
}
