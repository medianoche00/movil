package com.unp.emprendepiura.backend.di

import com.unp.emprendepiura.backend.core.config.AppConfig
import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.storage.LocalStorageService
import com.unp.emprendepiura.backend.core.storage.S3StorageService
import com.unp.emprendepiura.backend.core.storage.StorageService
import com.unp.emprendepiura.backend.features.admin.repository.AdminRepository
import com.unp.emprendepiura.backend.features.admin.service.AdminService
import com.unp.emprendepiura.backend.features.auth.repository.UsuarioRepository
import com.unp.emprendepiura.backend.features.auth.service.AuthService
import com.unp.emprendepiura.backend.features.catalog.repository.CatalogRepository
import com.unp.emprendepiura.backend.features.catalog.service.CatalogService
import com.unp.emprendepiura.backend.features.chat.repository.ChatRepository
import com.unp.emprendepiura.backend.features.chat.service.ChatService
import com.unp.emprendepiura.backend.features.chat.ws.ChatConnectionManager
import com.unp.emprendepiura.backend.features.orders.repository.OrderRepository
import com.unp.emprendepiura.backend.features.orders.service.OrderService
import com.unp.emprendepiura.backend.features.store.repository.StoreRepository
import com.unp.emprendepiura.backend.features.store.service.StoreService

/**
 * Contenedor de inyeccion de dependencias explicito y ligero (sin reflexion).
 */
class AppContainer(val config: AppConfig) {

    val databaseFactory: DatabaseFactory = DatabaseFactory(config.database)
    val jwtService: JwtService = JwtService(config.jwt)
    val storageService: StorageService = when (config.storage.provider) {
        "s3" -> S3StorageService(config.storage)
        else -> LocalStorageService(config.storage)
    }

    // Repositorios
    private val usuarioRepository = UsuarioRepository(databaseFactory)
    private val catalogRepository = CatalogRepository(databaseFactory)
    private val storeRepository = StoreRepository(databaseFactory)
    private val orderRepository = OrderRepository(databaseFactory)
    private val chatRepository = ChatRepository(databaseFactory)
    private val adminRepository = AdminRepository(databaseFactory)

    // WebSockets
    val chatConnectionManager = ChatConnectionManager()

    // Servicios de negocio
    val authService = AuthService(usuarioRepository, jwtService)
    val catalogService = CatalogService(catalogRepository)
    val storeService = StoreService(storeRepository)
    val orderService = OrderService(orderRepository, storeRepository)
    val chatService = ChatService(chatRepository, storeRepository, chatConnectionManager)
    val adminService = AdminService(adminRepository)

    fun close() {
        databaseFactory.close()
    }
}
