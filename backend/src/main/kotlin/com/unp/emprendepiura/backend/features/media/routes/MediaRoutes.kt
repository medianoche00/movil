package com.unp.emprendepiura.backend.features.media.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.storage.MediaFolder
import com.unp.emprendepiura.backend.core.storage.StorageService
import com.unp.emprendepiura.backend.features.media.dto.MediaUploadResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.toByteArray

private const val MAX_UPLOAD_BYTES = 10 * 1024 * 1024 // 10 MB

fun Route.mediaRoutes(storageService: StorageService) {
    authenticate(JwtService.AUTH_JWT) {
        route("/api/v1/media") {
            post("/{folder}") {
                val rawFolder = call.parameters["folder"].orEmpty()
                val folder = MediaFolder.fromRaw(rawFolder)
                    ?: throw BadRequestException(
                        "Carpeta inválida '$rawFolder'. Usa: productos, comprobantes, rostros o chat."
                    )

                var fileBytes: ByteArray? = null
                var fileName = "upload.jpg"
                var contentType = "application/octet-stream"

                val multipart = call.receiveMultipart()
                multipart.forEachPart { part ->
                    if (part is PartData.FileItem && fileBytes == null) {
                        fileName = part.originalFileName ?: "upload.jpg"
                        contentType = part.contentType?.toString() ?: "application/octet-stream"
                        fileBytes = part.provider().toByteArray()
                    }
                    part.dispose()
                }

                val bytes = fileBytes ?: throw BadRequestException("Adjunta un archivo en el campo multipart.")
                if (bytes.isEmpty()) throw BadRequestException("El archivo está vacío.")
                if (bytes.size > MAX_UPLOAD_BYTES) {
                    throw BadRequestException("El archivo supera el límite máximo de 10 MB.")
                }

                val publicUrl = storageService.upload(folder, fileName, contentType, bytes)
                call.respond(
                    HttpStatusCode.Created,
                    MediaUploadResponse(url = publicUrl, folder = folder.prefix, sizeBytes = bytes.size)
                )
            }
        }
    }
}
