package com.unp.emprendepiura.backend.core.error

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val error: String,
    val status: Int
)
