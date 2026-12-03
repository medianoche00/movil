package com.unp.emprendepiura.backend.core.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.unp.emprendepiura.backend.core.config.JwtConfig
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

class JwtService(val config: JwtConfig) {

    private val algorithm = Algorithm.HMAC256(config.secret)

    val verifier: JWTVerifier = JWT
        .require(algorithm)
        .withIssuer(config.issuer)
        .withAudience(config.audience)
        .build()

    fun generateToken(userId: String, dni: String, rol: String): String {
        val now = Instant.now()
        val expiresAt = now.plus(config.expirationHours, ChronoUnit.HOURS)
        return JWT.create()
            .withIssuer(config.issuer)
            .withAudience(config.audience)
            .withSubject(userId)
            .withClaim(CLAIM_USER_ID, userId)
            .withClaim(CLAIM_DNI, dni)
            .withClaim(CLAIM_ROL, rol)
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(expiresAt))
            .sign(algorithm)
    }

    companion object {
        const val AUTH_JWT = "auth-jwt"
        const val CLAIM_USER_ID = "user_id"
        const val CLAIM_DNI = "dni"
        const val CLAIM_ROL = "rol"
    }
}
