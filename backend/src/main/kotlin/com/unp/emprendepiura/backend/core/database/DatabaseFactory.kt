package com.unp.emprendepiura.backend.core.database

import com.unp.emprendepiura.backend.core.config.DatabaseConfig
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection

class DatabaseFactory(private val config: DatabaseConfig) {

    private val dataSource: HikariDataSource by lazy {
        val hikari = HikariConfig().apply {
            driverClassName = "org.postgresql.Driver"
            jdbcUrl = config.jdbcUrl
            username = config.user
            password = config.password
            maximumPoolSize = config.maxPoolSize
            minimumIdle = 1
            connectionTimeout = 10_000
            idleTimeout = 300_000
            maxLifetime = 1_200_000
            poolName = "EmprendePiura-RDS-Pool"
            isAutoCommit = true
            validate()
        }
        HikariDataSource(hikari)
    }

    fun getConnection(): Connection = dataSource.connection

    fun ping(): Boolean = runCatching {
        getConnection().use { conn ->
            conn.prepareStatement("SELECT 1").use { stmt ->
                stmt.executeQuery().use { rs -> rs.next() }
            }
        }
    }.getOrDefault(false)

    fun close() {
        if (!dataSource.isClosed) {
            dataSource.close()
        }
    }
}
