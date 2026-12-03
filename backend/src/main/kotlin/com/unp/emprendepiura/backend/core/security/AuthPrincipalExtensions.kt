package com.unp.emprendepiura.backend.core.security

import com.unp.emprendepiura.backend.core.error.ForbiddenException
import com.unp.emprendepiura.backend.core.error.UnauthorizedException
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal

data class AuthenticatedUser(
    val userId: String,
    val dni: String,
    val rol: String
)

fun ApplicationCall.authenticatedUser(): AuthenticatedUser {
    val principal = principal<JWTPrincipal>() ?: throw UnauthorizedException()
    val userId = principal.payload.getClaim(JwtService.CLAIM_USER_ID).asString()
        ?: throw UnauthorizedException()
    val dni = principal.payload.getClaim(JwtService.CLAIM_DNI).asString().orEmpty()
    val rol = principal.payload.getClaim(JwtService.CLAIM_ROL).asString().orEmpty()
    return AuthenticatedUser(userId = userId, dni = dni, rol = rol)
}

fun ApplicationCall.requireAdmin(): AuthenticatedUser {
    val user = authenticatedUser()
    if (!user.rol.equals("ADMIN", ignoreCase = true)) {
        throw ForbiddenException("Solo los administradores pueden acceder a este recurso.")
    }
    return user
}
