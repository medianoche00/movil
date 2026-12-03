package com.unp.emprendepiura.backend.features.auth.service

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.error.ConflictException
import com.unp.emprendepiura.backend.core.error.ForbiddenException
import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.core.error.UnauthorizedException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.PasswordHasher
import com.unp.emprendepiura.backend.features.auth.dto.AuthResponse
import com.unp.emprendepiura.backend.features.auth.dto.BiometricUpdateRequest
import com.unp.emprendepiura.backend.features.auth.dto.DniExistsResponse
import com.unp.emprendepiura.backend.features.auth.dto.LoginRequest
import com.unp.emprendepiura.backend.features.auth.dto.RegisterRequest
import com.unp.emprendepiura.backend.features.auth.dto.UsuarioDto
import com.unp.emprendepiura.backend.features.auth.repository.UsuarioRepository

class AuthService(
    private val usuarioRepository: UsuarioRepository,
    private val jwtService: JwtService
) {

    suspend fun login(request: LoginRequest): AuthResponse {
        val dni = request.dni.trim()
        if (dni.length != 8 || !dni.all { it.isDigit() }) {
            throw BadRequestException("El DNI debe tener exactamente 8 dígitos.")
        }
        val record = usuarioRepository.findByDniWithHash(dni)
            ?: throw UnauthorizedException("DNI o contraseña incorrectos.")

        if (!record.usuario.activo) {
            throw ForbiddenException("Tu cuenta ha sido desactivada por un administrador.")
        }
        if (!PasswordHasher.matches(request.password, record.passwordHash)) {
            throw UnauthorizedException("DNI o contraseña incorrectos.")
        }

        val token = jwtService.generateToken(
            userId = record.usuario.id,
            dni = record.usuario.dni,
            rol = record.usuario.rol
        )
        return AuthResponse(token = token, usuario = record.usuario)
    }

    suspend fun register(request: RegisterRequest): AuthResponse {
        val dni = request.dni.trim()
        if (dni.length != 8 || !dni.all { it.isDigit() }) {
            throw BadRequestException("El DNI debe tener exactamente 8 dígitos.")
        }
        if (request.nombre.isBlank()) {
            throw BadRequestException("El nombre completo es obligatorio.")
        }
        if (request.correo.isBlank() || !request.correo.contains("@")) {
            throw BadRequestException("Ingresa un correo electrónico válido.")
        }
        if (request.password.length < 6) {
            throw BadRequestException("La contraseña debe tener al menos 6 caracteres.")
        }
        if (usuarioRepository.existsByDni(dni)) {
            throw ConflictException("Ya existe una cuenta registrada con el DNI $dni.")
        }

        val passwordHash = PasswordHasher.hash(request.password)
        val created = usuarioRepository.create(request, passwordHash)
        val token = jwtService.generateToken(created.id, created.dni, created.rol)
        return AuthResponse(token = token, usuario = created)
    }

    suspend fun checkDniExists(dni: String): DniExistsResponse {
        val cleanDni = dni.trim()
        return DniExistsResponse(dni = cleanDni, existe = usuarioRepository.existsByDni(cleanDni))
    }

    suspend fun getProfile(userId: String): UsuarioDto =
        usuarioRepository.findById(userId)
            ?: throw NotFoundException("Usuario no encontrado.")

    suspend fun updateBiometrics(userId: String, request: BiometricUpdateRequest): UsuarioDto =
        usuarioRepository.updateBiometrics(userId, request)
            ?: throw NotFoundException("Usuario no encontrado.")

    suspend fun getActiveBiometricProfiles(): List<UsuarioDto> =
        usuarioRepository.listActiveBiometricProfiles()

    suspend fun getByDni(dni: String): UsuarioDto? =
        usuarioRepository.findByDniWithHash(dni.trim())?.usuario

    suspend fun biometricLogin(dni: String): AuthResponse {
        val cleanDni = dni.trim()
        val record = usuarioRepository.findByDniWithHash(cleanDni)
            ?: throw NotFoundException("Usuario con DNI $cleanDni no encontrado.")
        if (!record.usuario.activo) {
            throw ForbiddenException("Tu cuenta ha sido desactivada por un administrador.")
        }
        val token = jwtService.generateToken(record.usuario.id, record.usuario.dni, record.usuario.rol)
        return AuthResponse(token = token, usuario = record.usuario)
    }

    suspend fun upsertByDni(request: com.unp.emprendepiura.backend.features.auth.dto.UsuarioUpsertRequest): AuthResponse {
        val dni = request.dni.trim()
        if (dni.length != 8 || !dni.all { it.isDigit() }) {
            throw BadRequestException("El DNI debe tener exactamente 8 dígitos.")
        }
        val saved = usuarioRepository.upsertByDni(request)
        val token = jwtService.generateToken(saved.id, saved.dni, saved.rol)
        return AuthResponse(token = token, usuario = saved)
    }
}
