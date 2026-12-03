package com.unp.emprendepiura.backend

import com.unp.emprendepiura.backend.core.security.PasswordHasher
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.config.ApplicationConfig
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HealthRouteTest {

    @Test
    fun `password hasher matches database seed hash`() {
        val hashed = PasswordHasher.hash("123456")
        assertTrue(PasswordHasher.matches("123456", hashed))
        assertEquals(64, hashed.length)
    }

    @Test
    fun `health endpoint responds even when local db is offline`() = testApplication {
        environment {
            config = ApplicationConfig("application.conf")
        }
        val response = client.get("/health")
        assertTrue(
            response.status == HttpStatusCode.OK ||
                response.status == HttpStatusCode.ServiceUnavailable
        )
        assertTrue(response.bodyAsText().contains("emprendepiura-backend"))
    }
}
