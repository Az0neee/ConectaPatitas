package com.example.conectapatitas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Conversacion(
    val id: String = "",
    @SerialName("mascota_id") val mascotaId: String? = null,
    @SerialName("usuario_1_id") val usuario1Id: String = "",
    @SerialName("usuario_2_id") val usuario2Id: String = "",
    @SerialName("ultimo_mensaje") val ultimoMensaje: String? = null,
    @SerialName("ultima_actualizacion") val ultimaActualizacion: String? = null,

    // ¡NUEVAS COLUMNAS AQUÍ!
    @SerialName("ultimo_remitente_id") val ultimoRemitenteId: String? = null,
    @SerialName("no_leido") val noLeido: Boolean = false
)

@Serializable
data class NuevoChat(
    @SerialName("mascota_id") val mascotaId: String? = null,
    @SerialName("usuario_1_id") val usuario1Id: String,
    @SerialName("usuario_2_id") val usuario2Id: String
)

@Serializable
data class Mensaje(
    val id: String = "",
    @SerialName("chat_id") val chatId: String = "",
    @SerialName("remitente_id") val remitenteId: String = "",
    val contenido: String = "",
    @SerialName("creado_en") val creadoEn: String? = null
)

@Serializable
data class NuevoMensaje(
    @SerialName("chat_id") val chatId: String,
    @SerialName("remitente_id") val remitenteId: String,
    val contenido: String
)