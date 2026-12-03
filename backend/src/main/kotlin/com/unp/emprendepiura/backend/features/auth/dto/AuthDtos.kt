package com.unp.emprendepiura.backend.features.auth.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UsuarioDto(
    val id: String,
    val dni: String,
    val nombre: String,
    val correo: String,
    val telefono: String = "",
    val rol: String = "COMPRADOR",
    @SerialName("zona_piura")
    val zonaPiura: String = "Campus UNP",
    val huella: String = "",
    @SerialName("imagen_facial")
    val imagenFacial: String = "",
    @SerialName("vector_facial")
    val vectorFacial: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    val activo: Boolean = true,
    @SerialName("creado_en")
    val creadoEn: String = ""
)

@Serializable
data class LoginRequest(
    val dni: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val dni: String,
    val nombre: String,
    val correo: String,
    val telefono: String = "",
    val password: String,
    @SerialName("zona_piura")
    val zonaPiura: String = "Campus UNP",
    val huella: String = "",
    @SerialName("imagen_facial")
    val imagenFacial: String = "",
    @SerialName("vector_facial")
    val vectorFacial: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null
)

@Serializable
data class BiometricUpdateRequest(
    val huella: String? = null,
    @SerialName("imagen_facial")
    val imagenFacial: String? = null,
    @SerialName("vector_facial")
    val vectorFacial: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null
)

@Serializable
data class AuthResponse(
    val token: String,
    val usuario: UsuarioDto
)

@Serializable
data class DniExistsResponse(
    val dni: String,
    val existe: Boolean
)

@Serializable
data class BiometricLoginRequest(
    val dni: String
)

@Serializable
data class UsuarioUpsertRequest(
    val dni: String,
    val nombre: String,
    val correo: String,
    val telefono: String = "",
    @SerialName("password_hash")
    val passwordHash: String,
    @SerialName("zona_piura")
    val zonaPiura: String = "Campus UNP",
    val huella: String = "",
    @SerialName("imagen_facial")
    val imagenFacial: String = "",
    @SerialName("vector_facial")
    val vectorFacial: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null
)
