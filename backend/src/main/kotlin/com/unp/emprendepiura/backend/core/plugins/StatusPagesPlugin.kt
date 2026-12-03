package com.unp.emprendepiura.backend.core.plugins

import com.unp.emprendepiura.backend.core.error.DomainException
import com.unp.emprendepiura.backend.core.error.ErrorResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException as KtorBadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import org.postgresql.util.PSQLException
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("StatusPagesPlugin")

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<DomainException> { call, cause ->
            call.respond(
                cause.statusCode,
                ErrorResponse(error = cause.message, status = cause.statusCode.value)
            )
        }

        exception<KtorBadRequestException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(
                    error = cause.cause?.message ?: "Cuerpo de solicitud JSON inválido.",
                    status = HttpStatusCode.BadRequest.value
                )
            )
        }

        exception<PSQLException> { call, cause ->
            val sqlState = cause.sqlState
            val cleanMessage = cause.serverErrorMessage?.message ?: cause.message ?: "Error de base de datos."
            val status = when (sqlState) {
                "23505" -> HttpStatusCode.Conflict         // unique_violation
                "23503", "23514", "P0001" -> HttpStatusCode.BadRequest // fk/check/raise_exception
                else -> HttpStatusCode.InternalServerError
            }
            if (status == HttpStatusCode.InternalServerError) {
                logger.error("Error PostgreSQL no controlado [{}]: {}", sqlState, cleanMessage, cause)
            }
            call.respond(status, ErrorResponse(error = cleanMessage, status = status.value))
        }

        exception<Throwable> { call, cause ->
            logger.error("Error interno no controlado", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    error = "Ocurrió un error interno en el servidor.",
                    status = HttpStatusCode.InternalServerError.value
                )
            )
        }
    }
}
