package com.example.conectapatitas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Mensaje(
    val id: String = "",

    @SerialName("chat_id")
    val conversacionId: String = "",

    @SerialName("emisor_id")
    val emisorId: String = "",

    val contenido: String = "",

    val leido: Boolean = false,

    @SerialName("creado_en")
    val timestamp: String = "" // Cambiado a String para el formato de fecha de Supabase
)