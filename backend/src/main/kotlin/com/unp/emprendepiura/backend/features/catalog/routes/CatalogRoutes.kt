package com.unp.emprendepiura.backend.features.catalog.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.features.catalog.service.CatalogService
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route

fun Route.catalogRoutes(catalogService: CatalogService) {
    route("/api/v1/catalog") {
        get("/categorias") {
            call.respond(HttpStatusCode.OK, catalogService.getActiveCategories())
        }

        get("/emprendimientos") {
            call.respond(HttpStatusCode.OK, catalogService.getApprovedStores())
        }

        get("/emprendimientos/{id}") {
            val id = call.parameters["id"] ?: throw BadRequestException("Falta el id del emprendimiento.")
            call.respond(HttpStatusCode.OK, catalogService.getStoreById(id))
        }

        get("/productos") {
            val categoryId = call.request.queryParameters["categoria_id"]
            val zone = call.request.queryParameters["zona"]
            val query = call.request.queryParameters["q"]
            call.respond(HttpStatusCode.OK, catalogService.getActiveProducts(categoryId, zone, query))
        }

        get("/productos/{id}") {
            val id = call.parameters["id"] ?: throw BadRequestException("Falta el id del producto.")
            call.respond(HttpStatusCode.OK, catalogService.getProductById(id))
        }
    }
}
