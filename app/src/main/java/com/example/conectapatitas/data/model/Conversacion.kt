package com.example.conectapatitas.data.model

data class Conversacion(
    val id: String = "",
    val mascotaId: String = "",
    val usuario1Id: String = "",
    val usuario2Id: String = "",
    val ultimoMensaje: String = "",
    val ultimaActualizacion: Long = 0L
)
