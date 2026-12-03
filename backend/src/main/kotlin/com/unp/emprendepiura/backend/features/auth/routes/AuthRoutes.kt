package com.unp.emprendepiura.backend.features.auth.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.authenticatedUser
import com.unp.emprendepiura.backend.features.auth.dto.BiometricUpdateRequest
import com.unp.emprendepiura.backend.features.auth.dto.LoginRequest
import com.unp.emprendepiura.backend.features.auth.dto.RegisterRequest
import com.unp.emprendepiura.backend.features.auth.service.AuthService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(authService: AuthService) {
    route("/api/v1/auth") {
        post("/login") {
            val request = call.receive<LoginRequest>()
            call.respond(HttpStatusCode.OK, authService.login(request))
        }

        post("/register") {
            val request = call.receive<RegisterRequest>()
            call.respond(HttpStatusCode.Created, authService.register(request))
        }

        get("/exists/{dni}") {
            val dni = call.parameters["dni"] ?: throw BadRequestException("Falta el parámetro dni.")
            call.respond(HttpStatusCode.OK, authService.checkDniExists(dni))
        }

        get("/biometric-profiles") {
            call.respond(HttpStatusCode.OK, authService.getActiveBiometricProfiles())
        }

        get("/by-dni/{dni}") {
            val dni = call.parameters["dni"] ?: throw BadRequestException("Falta el parámetro dni.")
            val user = authService.getByDni(dni)
            if (user == null) {
                call.respond(HttpStatusCode.NoContent)
            } else {
                call.respond(HttpStatusCode.OK, user)
            }
        }

        post("/biometric-login") {
            val req = call.receive<com.unp.emprendepiura.backend.features.auth.dto.BiometricLoginRequest>()
            call.respond(HttpStatusCode.OK, authService.biometricLogin(req.dni))
        }

        post("/upsert") {
            val req = call.receive<com.unp.emprendepiura.backend.features.auth.dto.UsuarioUpsertRequest>()
            call.respond(HttpStatusCode.OK, authService.upsertByDni(req))
        }

        authenticate(JwtService.AUTH_JWT) {
            get("/me") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, authService.getProfile(user.userId))
            }

            patch("/me/biometrics") {
                val user = call.authenticatedUser()
                val request = call.receive<BiometricUpdateRequest>()
                call.respond(HttpStatusCode.OK, authService.updateBiometrics(user.userId, request))
            }
        }
    }
}
