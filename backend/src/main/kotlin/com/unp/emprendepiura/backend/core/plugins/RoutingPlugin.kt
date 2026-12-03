package com.unp.emprendepiura.backend.core.plugins

import com.unp.emprendepiura.backend.di.AppContainer
import com.unp.emprendepiura.backend.features.admin.routes.adminRoutes
import com.unp.emprendepiura.backend.features.auth.routes.authRoutes
import com.unp.emprendepiura.backend.features.catalog.routes.catalogRoutes
import com.unp.emprendepiura.backend.features.chat.routes.chatRoutes
import com.unp.emprendepiura.backend.features.media.routes.mediaRoutes
import com.unp.emprendepiura.backend.features.orders.routes.orderRoutes
import com.unp.emprendepiura.backend.features.store.routes.storeRoutes
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.http.content.staticFiles
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class HealthResponse(
    val status: String,
    val service: String = "emprendepiura-backend",
    val database: String,
    val storageProvider: String
)

fun Application.configureRouting(container: AppContainer) {
    routing {
        // Endpoint de salud para ALB / EC2 / monitoreo
        get("/health") {
            val dbHealthy = container.databaseFactory.ping()
            val status = if (dbHealthy) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable
            call.respond(
                status,
                HealthResponse(
                    status = if (dbHealthy) "UP" else "DEGRADED",
                    database = if (dbHealthy) "CONNECTED" else "UNREACHABLE",
                    storageProvider = container.config.storage.provider
                )
            )
        }

        // Sirve archivos locales solo cuando STORAGE_PROVIDER=local
        if (container.config.storage.provider != "s3") {
            val uploadDir = File(container.config.storage.localDir).apply { mkdirs() }
            staticFiles("/uploads", uploadDir)
        }

        // Modulos de negocio
        authRoutes(container.authService)
        catalogRoutes(container.catalogService)
        storeRoutes(container.storeService)
        orderRoutes(container.orderService)
        chatRoutes(container.chatService, container.chatConnectionManager, container.jwtService)
        adminRoutes(container.adminService)
        mediaRoutes(container.storageService)
    }
}
