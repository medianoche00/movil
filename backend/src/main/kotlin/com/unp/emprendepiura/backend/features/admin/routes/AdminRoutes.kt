package com.unp.emprendepiura.backend.features.admin.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.requireAdmin
import com.unp.emprendepiura.backend.features.admin.dto.CreateCategoryRequest
import com.unp.emprendepiura.backend.features.admin.dto.ModerateProductRequest
import com.unp.emprendepiura.backend.features.admin.dto.ResolveStoreRequest
import com.unp.emprendepiura.backend.features.admin.dto.ToggleActiveRequest
import com.unp.emprendepiura.backend.features.admin.dto.ToggleCategoryRequest
import com.unp.emprendepiura.backend.features.admin.service.AdminService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.adminRoutes(adminService: AdminService) {
    authenticate(JwtService.AUTH_JWT) {
        route("/api/v1/admin") {
            get("/snapshot") {
                call.requireAdmin()
                call.respond(HttpStatusCode.OK, adminService.getSnapshot())
            }

            patch("/usuarios/{id}/activo") {
                call.requireAdmin()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id del usuario.")
                val req = call.receive<ToggleActiveRequest>()
                adminService.setUserActive(id, req.activo)
                call.respond(HttpStatusCode.NoContent)
            }

            patch("/emprendimientos/{id}/estado") {
                call.requireAdmin()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id del emprendimiento.")
                val req = call.receive<ResolveStoreRequest>()
                adminService.resolveStore(id, req)
                call.respond(HttpStatusCode.NoContent)
            }

            post("/categorias") {
                call.requireAdmin()
                val req = call.receive<CreateCategoryRequest>()
                call.respond(HttpStatusCode.Created, adminService.createCategory(req))
            }

            patch("/categorias/{id}/activa") {
                call.requireAdmin()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de la categoría.")
                val req = call.receive<ToggleCategoryRequest>()
                adminService.setCategoryActive(id, req.activa)
                call.respond(HttpStatusCode.NoContent)
            }

            patch("/productos/{id}/estado") {
                call.requireAdmin()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id del producto.")
                val req = call.receive<ModerateProductRequest>()
                adminService.moderateProduct(id, req.estado)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
