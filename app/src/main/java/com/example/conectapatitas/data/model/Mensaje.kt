package com.example.conectapatitas.data.model

data class Mensaje(
    val id: String = "",
    val conversacionId: String = "",
    val emisorId: String = "",
    val contenido: String = "",
    val leido: Boolean = false,
    val timestamp: Long = 0L
)
