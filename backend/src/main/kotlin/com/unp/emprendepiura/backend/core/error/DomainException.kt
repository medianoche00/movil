package com.unp.emprendepiura.backend.core.error

import io.ktor.http.HttpStatusCode

sealed class DomainException(
    val statusCode: HttpStatusCode,
    override val message: String
) : RuntimeException(message)

class BadRequestException(message: String) :
    DomainException(HttpStatusCode.BadRequest, message)

class UnauthorizedException(message: String = "Credenciales inválidas o sesión expirada.") :
    DomainException(HttpStatusCode.Unauthorized, message)

class ForbiddenException(message: String = "No tienes permisos para realizar esta acción.") :
    DomainException(HttpStatusCode.Forbidden, message)

class NotFoundException(message: String) :
    DomainException(HttpStatusCode.NotFound, message)

class ConflictException(message: String) :
    DomainException(HttpStatusCode.Conflict, message)
