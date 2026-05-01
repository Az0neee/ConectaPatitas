package com.example.conectapatitas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Mascota(
    val id: String = "",

    @SerialName("id_publicador")
    val idPublicador: String = "",

    val nombre: String = "",
    val especie: String = "",
    val raza: String = "",

    // Agregamos '?' para evitar que la app crashee si la base de datos devuelve nulo
    @SerialName("edad_meses")
    val edadMeses: Int? = 0,

    val descripcion: String = "",

    @SerialName("foto_url")
    val fotoUrl: String? = null,

    val ciudad: String = "",
    val region: String = "",

    @SerialName("estado_adopcion")
    val estadoAdopcion: String = "disponible",

    // Agregamos '?' aquí también
    val likes: Int? = 0
)