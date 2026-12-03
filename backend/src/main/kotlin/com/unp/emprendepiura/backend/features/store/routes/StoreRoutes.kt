package com.unp.emprendepiura.backend.features.store.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.authenticatedUser
import com.unp.emprendepiura.backend.features.store.dto.ProductStatusPatchRequest
import com.unp.emprendepiura.backend.features.store.dto.ProductUpsertRequest
import com.unp.emprendepiura.backend.features.store.dto.StoreUpsertRequest
import com.unp.emprendepiura.backend.features.store.service.StoreService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.storeRoutes(storeService: StoreService) {
    authenticate(JwtService.AUTH_JWT) {
        route("/api/v1/store") {
            get("/me") {
                val user = call.authenticatedUser()
                val store = storeService.getMyStore(user.userId)
                if (store == null) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.OK, store)
                }
            }

            put("/me") {
                val user = call.authenticatedUser()
                val req = call.receive<StoreUpsertRequest>()
                call.respond(HttpStatusCode.OK, storeService.upsertMyStore(user.userId, req))
            }

            delete("/me/solicitud") {
                val user = call.authenticatedUser()
                storeService.cancelPendingApplication(user.userId)
                call.respond(HttpStatusCode.NoContent)
            }

            get("/me/productos") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, storeService.getMyProducts(user.userId))
            }

            post("/me/productos") {
                val user = call.authenticatedUser()
                val req = call.receive<ProductUpsertRequest>()
                call.respond(HttpStatusCode.Created, storeService.createProduct(user.userId, req))
            }

            put("/me/productos/{productoId}") {
                val user = call.authenticatedUser()
                val productId = call.parameters["productoId"]
                    ?: throw BadRequestException("Falta el parámetro productoId.")
                val req = call.receive<ProductUpsertRequest>()
                call.respond(HttpStatusCode.OK, storeService.updateProduct(user.userId, productId, req))
            }

            patch("/me/productos/{productoId}/estado") {
                val user = call.authenticatedUser()
                val productId = call.parameters["productoId"]
                    ?: throw BadRequestException("Falta el parámetro productoId.")
                val req = call.receive<ProductStatusPatchRequest>()
                storeService.changeProductStatus(user.userId, productId, req.estado)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
