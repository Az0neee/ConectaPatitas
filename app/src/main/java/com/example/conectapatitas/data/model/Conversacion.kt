package com.example.conectapatitas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Conversacion(
    val id: String = "",

    @SerialName("mascota_id")
    val mascotaId: String? = null, // Usamos String? por si hay chats que no son de una mascota específica

    @SerialName("usuario_1_id")
    val usuario1Id: String = "",

    @SerialName("usuario_2_id")
    val usuario2Id: String = "",

    @SerialName("ultimo_mensaje")
    val ultimoMensaje: String = "",

    @SerialName("ultima_actualizacion")
    val ultimaActualizacion: String = "" // Cambiado a String para el formato de fecha de Supabase
)