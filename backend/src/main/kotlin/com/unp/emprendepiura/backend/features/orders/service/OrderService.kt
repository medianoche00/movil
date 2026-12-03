package com.unp.emprendepiura.backend.features.orders.service

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.error.ForbiddenException
import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.features.orders.dto.CreateOrderRequest
import com.unp.emprendepiura.backend.features.orders.dto.OrdenDto
import com.unp.emprendepiura.backend.features.orders.dto.UpdateOrderStatusRequest
import com.unp.emprendepiura.backend.features.orders.repository.OrderRepository
import com.unp.emprendepiura.backend.features.store.repository.StoreRepository

class OrderService(
    private val orderRepository: OrderRepository,
    private val storeRepository: StoreRepository
) {

    suspend fun createOrder(buyerId: String, req: CreateOrderRequest): OrdenDto {
        if (req.items.isEmpty()) throw BadRequestException("El pedido debe incluir al menos un producto.")
        if (req.tipoEntrega !in setOf("PUNTO_ENCUENTRO", "DELIVERY")) {
            throw BadRequestException("Tipo de entrega inválido.")
        }
        if (req.metodoPago !in setOf("CONTRA_ENTREGA", "YAPE_PLIN")) {
            throw BadRequestException("Método de pago inválido.")
        }
        if (req.direccionOPunto.isBlank()) {
            throw BadRequestException("Especifica la dirección o punto de encuentro.")
        }
        return orderRepository.createOrderAtomic(buyerId, req)
    }

    suspend fun getBuyerOrders(buyerId: String): List<OrdenDto> =
        orderRepository.listByBuyer(buyerId)

    suspend fun getMyStoreOrders(userId: String): List<OrdenDto> {
        val store = storeRepository.findByOwnerId(userId)
            ?: throw NotFoundException("No tienes un emprendimiento registrado.")
        return orderRepository.listByStore(store.id)
    }

    suspend fun updateOrderStatus(
        userId: String,
        userRole: String,
        orderId: String,
        req: UpdateOrderStatusRequest
    ): OrdenDto {
        val newStatus = req.estado.trim().uppercase()
        if (newStatus !in setOf("CONFIRMADO", "EN_CAMINO", "ENTREGADO", "CANCELADO")) {
            throw BadRequestException("Estado de orden inválido.")
        }
        val order = orderRepository.findById(orderId)
            ?: throw NotFoundException("Orden no encontrada.")

        val myStore = storeRepository.findByOwnerId(userId)
        val isBuyer = order.compradorId == userId
        val isStoreOwner = myStore?.id == order.emprendimientoId
        val isAdmin = userRole.equals("ADMIN", ignoreCase = true)

        if (!isBuyer && !isStoreOwner && !isAdmin) {
            throw ForbiddenException("No tienes permisos sobre esta orden.")
        }
        if (isBuyer && !isStoreOwner && !isAdmin && newStatus != "CANCELADO") {
            throw ForbiddenException("Como comprador solo puedes cancelar tu pedido.")
        }

        val resolvedBy = req.resueltoPor.ifBlank {
            when {
                isAdmin -> "ADMIN"
                isStoreOwner -> "EMPRENDEDOR"
                else -> "COMPRADOR"
            }
        }
        return orderRepository.updateOrderStatus(orderId, newStatus, req.motivo, resolvedBy)
    }
}
