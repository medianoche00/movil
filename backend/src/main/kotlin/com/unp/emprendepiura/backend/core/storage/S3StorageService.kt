package com.unp.emprendepiura.backend.core.storage

import com.unp.emprendepiura.backend.core.config.StorageConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import java.util.UUID

/**
 * Implementacion de almacenamiento sobre Amazon S3 (AWS SDK v2).
 * Usa la cadena de credenciales por defecto de AWS (IAM Role en EC2 o env vars en local).
 */
class S3StorageService(private val config: StorageConfig) : StorageService {

    private val s3Client: S3Client by lazy {
        S3Client.builder()
            .region(Region.of(config.s3Region))
            .build()
    }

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
        val objectKey = "${folder.prefix}/${UUID.randomUUID()}.$cleanExt"

        val request = PutObjectRequest.builder()
            .bucket(config.s3Bucket)
            .key(objectKey)
            .contentType(contentType)
            .build()

        s3Client.putObject(request, RequestBody.fromBytes(bytes))
        buildPublicUrl(objectKey)
    }

    override suspend fun deleteByKey(objectKey: String) = withContext(Dispatchers.IO) {
        val request = DeleteObjectRequest.builder()
            .bucket(config.s3Bucket)
            .key(objectKey)
            .build()
        s3Client.deleteObject(request)
        Unit
    }

    private fun buildPublicUrl(objectKey: String): String {
        val base = config.s3PublicBaseUrl.ifBlank {
            "https://${config.s3Bucket}.s3.${config.s3Region}.amazonaws.com"
        }
        return "$base/$objectKey"
    }
}
