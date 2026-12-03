package com.unp.emprendepiura.core.network

import com.unp.emprendepiura.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

/*
 * Archivo: ApiClient.kt
 * Proposito: Cliente HTTP + WebSocket unificado hacia el backend Kotlin/Ktor en AWS EC2,
 *            con inyeccion automatica de Bearer JWT, manejo uniforme de errores y subida S3.
 */
object ApiClient {

    val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/')

    val wsBaseUrl: String
        get() = baseUrl
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")

    @Volatile
    var authToken: String? = null

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val http = HttpClient(OkHttp) {
        engine {
            config {
                pingInterval(15, TimeUnit.SECONDS)
                connectTimeout(15, TimeUnit.SECONDS)
                readTimeout(30, TimeUnit.SECONDS)
                writeTimeout(30, TimeUnit.SECONDS)
                retryOnConnectionFailure(true)
            }
        }
        install(ContentNegotiation) {
            json(json)
        }
        install(WebSockets) {
            pingIntervalMillis = 15_000
        }
        defaultRequest {
            url("$baseUrl/")
            authToken?.takeIf { it.isNotBlank() }?.let { token ->
                header(HttpHeaders.Authorization, "Bearer $token")
            }
        }
    }

    @Serializable
    data class ApiErrorBody(val error: String? = null, val status: Int? = null)

    @Serializable
    data class MediaUploadResponse(val url: String)

    suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
        if (status.isSuccess()) return body()
        val raw = runCatching { bodyAsText() }.getOrDefault("")
        val parsed = runCatching { json.decodeFromString<ApiErrorBody>(raw).error }.getOrNull()
        throw IllegalStateException(parsed?.takeIf { it.isNotBlank() } ?: "Error HTTP ${status.value}")
    }

    suspend fun HttpResponse.ensureSuccess() {
        if (status.isSuccess()) return
        val raw = runCatching { bodyAsText() }.getOrDefault("")
        val parsed = runCatching { json.decodeFromString<ApiErrorBody>(raw).error }.getOrNull()
        throw IllegalStateException(parsed?.takeIf { it.isNotBlank() } ?: "Error HTTP ${status.value}")
    }

    suspend fun uploadMedia(
        folder: String,
        fileName: String,
        bytes: ByteArray,
        contentType: String = "image/jpeg"
    ): String {
        val response = http.submitFormWithBinaryData(
            url = "api/v1/media/$folder",
            formData = formData {
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, contentType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                })
            }
        )
        return response.bodyOrThrow<MediaUploadResponse>().url
    }
}
