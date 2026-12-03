package com.unp.emprendepiura.backend.features.media.dto

import kotlinx.serialization.Serializable

@Serializable
data class MediaUploadResponse(
    val url: String,
    val folder: String,
    val sizeBytes: Int
)
