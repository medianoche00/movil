package com.unp.emprendepiura.backend.features.store.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StoreUpsertRequest(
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
    val telefonoContacto: String,
    @SerialName("numero_yape_plin")
    val numeroYapePlin: String = "",
    @SerialName("qr_pago_url")
    val qrPagoUrl: String? = null,
    @SerialName("logo_url")
    val logoUrl: String? = null
)

@Serializable
data class ProductUpsertRequest(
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
    val destacado: Boolean = false
)

@Serializable
data class ProductStatusPatchRequest(
    val estado: String
)
