package com.unp.emprendepiura.backend.core.storage

enum class MediaFolder(val prefix: String) {
    PRODUCTOS("productos"),
    COMPROBANTES("comprobantes"),
    ROSTROS("rostros"),
    CHAT("chat");

    companion object {
        fun fromRaw(raw: String): MediaFolder? = entries.firstOrNull {
            it.prefix.equals(raw.trim(), ignoreCase = true)
        }
    }
}

interface StorageService {
    suspend fun upload(
        folder: MediaFolder,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): String

    suspend fun deleteByKey(objectKey: String)
}
