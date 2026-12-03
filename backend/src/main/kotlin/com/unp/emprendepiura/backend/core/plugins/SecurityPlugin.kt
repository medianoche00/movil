package com.unp.emprendepiura.backend.core.plugins

import com.unp.emprendepiura.backend.core.error.ErrorResponse
import com.unp.emprendepiura.backend.core.security.JwtService
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.response.respond

fun Application.configureSecurity(jwtService: JwtService) {
    install(Authentication) {
        jwt(JwtService.AUTH_JWT) {
            realm = jwtService.config.realm
            verifier(jwtService.verifier)
            validate { credential ->
                val userId = credential.payload.getClaim(JwtService.CLAIM_USER_ID).asString()
                if (!userId.isNullOrBlank()) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse(
                        error = "Token JWT inválido o ausente.",
                        status = HttpStatusCode.Unauthorized.value
                    )
                )
            }
        }
    }
}
