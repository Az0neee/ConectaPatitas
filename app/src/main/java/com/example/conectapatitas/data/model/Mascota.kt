package com.example.conectapatitas.data.model

data class Mascota(
    val id: String = "",
    val nombre: String = "",
    val especie: String = "",
    val raza: String = "",
    val edadMeses: Int = 0,
    val region: String = "",
    val ciudad: String = "", // ¡NUEVO! Para filtrar por ciudad
    val likes: Int = 0, // ¡NUEVO! Recuento de me gustas
    val descripcion: String = "",
    val fotosUrl: List<String> = emptyList(),
    val estadoAdopcion: String = "disponible",
    val idPublicador: String = "",
    val idAdoptante: String = ""
)