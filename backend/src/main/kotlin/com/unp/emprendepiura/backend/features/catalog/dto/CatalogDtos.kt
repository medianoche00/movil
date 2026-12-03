package com.unp.emprendepiura.backend.features.catalog.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CategoriaDto(
    val id: String,
    val nombre: String,
    val icono: String = "category",
    val orden: Int = 0,
    val activa: Boolean = true
)

@Serializable
data class EmprendimientoDto(
    val id: String,
    @SerialName("usuario_id")
    val usuarioId: String,
    @SerialName("nombre_tienda")
    val nombreTienda: String,
    val descripcion: String = "",
    @SerialName("categoria_principal")
    val categoriaPrincipal: String = "Alimentos y Postres",
    @SerialName("zona_piura")
    val zonaPiura: String = "Campus UNP",
    @SerialName("punto_encuentro_habitual")
    val puntoEncuentroHabitual: String = "Puerta Principal UNP",
    @SerialName("telefono_contacto")
    val telefonoContacto: String = "",
    @SerialName("numero_yape_plin")
    val numeroYapePlin: String = "",
    @SerialName("qr_pago_url")
    val qrPagoUrl: String? = null,
    @SerialName("logo_url")
    val logoUrl: String? = null,
    val estado: String = "PENDIENTE",
    @SerialName("motivo_revision")
    val motivoRevision: String = "",
    @SerialName("creado_en")
    val creadoEn: String = ""
)

@Serializable
data class ProductoDto(
    val id: String,
    @SerialName("emprendimiento_id")
    val emprendimientoId: String,
    @SerialName("categoria_id")
    val categoriaId: String,
    val titulo: String,
    val descripcion: String = "",
    val precio: Double,
    val stock: Int,
    @SerialName("zona_piura")
    val zonaPiura: String = "Campus UNP",
    @SerialName("imagen_url")
    val imagenUrl: String? = null,
    val estado: String = "ACTIVO",
    val destacado: Boolean = false,
    @SerialName("nombre_tienda")
    val nombreTienda: String = "",
    @SerialName("nombre_categoria")
    val nombreCategoria: String = ""
)
