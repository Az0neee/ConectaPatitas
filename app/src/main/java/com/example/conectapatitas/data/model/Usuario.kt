package com.example.conectapatitas.data.model

data class Usuario(
    val id: String = "",
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val esRefugio: Boolean = false,
    val region: String = "",
    val ciudad: String = "",
    val fotoPerfilUrl: String = "",
    val biografia: String = "Amante de los animales 🐶🐱",
    val mascotasAdoptadasIds: List<String> = emptyList()
)