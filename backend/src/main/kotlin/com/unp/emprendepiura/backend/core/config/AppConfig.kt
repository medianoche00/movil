package com.unp.emprendepiura.backend.core.config

import io.ktor.server.config.ApplicationConfig

data class AppConfig(
    val database: DatabaseConfig,
    val jwt: JwtConfig,
    val storage: StorageConfig
) {
    companion object {
        fun from(config: ApplicationConfig): AppConfig = AppConfig(
            database = DatabaseConfig(
                host = config.property("database.host").getString(),
                port = config.property("database.port").getString().toInt(),
                name = config.property("database.name").getString(),
                user = config.property("database.user").getString(),
                password = config.property("database.password").getString(),
                sslMode = config.property("database.sslMode").getString(),
                maxPoolSize = config.property("database.maxPoolSize").getString().toInt()
            ),
            jwt = JwtConfig(
                secret = config.property("jwt.secret").getString(),
                issuer = config.property("jwt.issuer").getString(),
                audience = config.property("jwt.audience").getString(),
                realm = config.property("jwt.realm").getString(),
                expirationHours = config.property("jwt.expirationHours").getString().toLong()
            ),
            storage = StorageConfig(
                provider = config.property("storage.provider").getString().lowercase(),
                localDir = config.property("storage.localDir").getString(),
                publicBaseUrl = config.property("storage.publicBaseUrl").getString().trimEnd('/'),
                s3Bucket = config.property("storage.s3Bucket").getString(),
                s3Region = config.property("storage.s3Region").getString(),
                s3PublicBaseUrl = config.property("storage.s3PublicBaseUrl").getString().trimEnd('/')
            )
        )
    }
}

data class DatabaseConfig(
    val host: String,
    val port: Int,
    val name: String,
    val user: String,
    val password: String,
    val sslMode: String,
    val maxPoolSize: Int
) {
    val jdbcUrl: String
        get() = "jdbc:postgresql://$host:$port/$name?sslmode=$sslMode"
}

data class JwtConfig(
    val secret: String,
    val issuer: String,
    val audience: String,
    val realm: String,
    val expirationHours: Long
)

data class StorageConfig(
    val provider: String,
    val localDir: String,
    val publicBaseUrl: String,
    val s3Bucket: String,
    val s3Region: String,
    val s3PublicBaseUrl: String
)
