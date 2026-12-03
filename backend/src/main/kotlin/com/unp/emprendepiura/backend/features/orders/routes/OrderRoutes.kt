package com.unp.emprendepiura.backend.features.orders.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.authenticatedUser
import com.unp.emprendepiura.backend.features.orders.dto.CreateOrderRequest
import com.unp.emprendepiura.backend.features.orders.dto.UpdateOrderStatusRequest
import com.unp.emprendepiura.backend.features.orders.service.OrderService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.orderRoutes(orderService: OrderService) {
    authenticate(JwtService.AUTH_JWT) {
        route("/api/v1/orders") {
            post {
                val user = call.authenticatedUser()
                val req = call.receive<CreateOrderRequest>()
                call.respond(HttpStatusCode.Created, orderService.createOrder(user.userId, req))
            }

            get("/mis-compras") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, orderService.getBuyerOrders(user.userId))
            }

            get("/mi-tienda") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, orderService.getMyStoreOrders(user.userId))
            }

            patch("/{orderId}/estado") {
                val user = call.authenticatedUser()
                val orderId = call.parameters["orderId"]
                    ?: throw BadRequestException("Falta el parámetro orderId.")
                val req = call.receive<UpdateOrderStatusRequest>()
                val updated = orderService.updateOrderStatus(user.userId, user.rol, orderId, req)
                call.respond(HttpStatusCode.OK, updated)
            }
        }
    }
}
