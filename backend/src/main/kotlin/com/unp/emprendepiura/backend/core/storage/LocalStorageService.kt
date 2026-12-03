package com.unp.emprendepiura.backend.core.storage

import com.unp.emprendepiura.backend.core.config.StorageConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

/**
 * Almacenamiento local para desarrollo/pruebas sin requerir bucket S3 todavia.
 * Los archivos se sirven estaticamente en /uploads/{folder}/{archivo}.
 */
class LocalStorageService(private val config: StorageConfig) : StorageService {

    override suspend fun upload(
        folder: MediaFolder,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): String = withContext(Dispatchers.IO) {
        val cleanExt = fileName.substringAfterLast('.', "jpg")
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "jpg" }
        val generatedName = "${UUID.randomUUID()}.$cleanExt"
        val dir = Path.of(config.localDir, folder.prefix)
        Files.createDirectories(dir)
        Files.write(dir.resolve(generatedName), bytes)
        "${config.publicBaseUrl}/uploads/${folder.prefix}/$generatedName"
    }

    override suspend fun deleteByKey(objectKey: String) = withContext(Dispatchers.IO) {
        val target = Path.of(config.localDir, objectKey).normalize()
        Files.deleteIfExists(target)
        Unit
    }
}
