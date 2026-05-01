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

    @SerialName("edad_meses")
    val edadMeses: Int = 0,

    val descripcion: String = "",

    @SerialName("foto_url") // Esta es la línea que arregla el error 'Unresolved reference'
    val fotoUrl: String? = null,

    val ciudad: String = "",
    val region: String = "",

    @SerialName("estado_adopcion")
    val estadoAdopcion: String = "disponible",

    val likes: Int = 0
)