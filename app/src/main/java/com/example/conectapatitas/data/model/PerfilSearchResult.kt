package com.example.conectapatitas.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PerfilSearchResult(
    val id: String = "",
    val nombre: String = "",
    val username: String? = null,
    val avatar_url: String? = null,
    val region: String? = null,
    val ciudad: String? = null,
    val biografia: String? = null
)
