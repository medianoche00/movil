package com.unp.emprendepiura.backend.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Types
import java.time.OffsetDateTime
import java.util.UUID

suspend fun <T> DatabaseFactory.dbQuery(block: (Connection) -> T): T =
    withContext(Dispatchers.IO) {
        getConnection().use { conn -> block(conn) }
    }

suspend fun <T> DatabaseFactory.dbTransaction(block: (Connection) -> T): T =
    withContext(Dispatchers.IO) {
        getConnection().use { conn ->
            val previousAutoCommit = conn.autoCommit
            conn.autoCommit = false
            try {
                val result = block(conn)
                conn.commit()
                result
            } catch (e: Throwable) {
                conn.rollback()
                throw e
            } finally {
                conn.autoCommit = previousAutoCommit
            }
        }
    }

inline fun <T> ResultSet.mapRows(mapper: (ResultSet) -> T): List<T> {
    val items = mutableListOf<T>()
    while (next()) {
        items += mapper(this)
    }
    return items
}

fun ResultSet.getIsoTimestamp(column: String): String =
    getObject(column, OffsetDateTime::class.java)?.toInstant()?.toString().orEmpty()

fun ResultSet.getNullableIsoTimestamp(column: String): String? =
    getObject(column, OffsetDateTime::class.java)?.toInstant()?.toString()

fun PreparedStatement.setNullableUuid(index: Int, value: String?) {
    if (value.isNullOrBlank()) {
        setNull(index, Types.OTHER)
    } else {
        setObject(index, UUID.fromString(value))
    }
}

fun String.toUuidOrThrow(fieldName: String = "id"): UUID =
    runCatching { UUID.fromString(trim()) }.getOrElse {
        throw com.unp.emprendepiura.backend.core.error.BadRequestException(
            "El parámetro '$fieldName' no es un UUID válido."
        )
    }
