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
    val edadMeses: Int? = 0,

    val descripcion: String = "",

    // AHORA ES UNA LISTA DE TEXTOS EN LUGAR DE UN SOLO STRING
    @SerialName("fotos_url")
    val fotosUrl: List<String> = emptyList(),

    val ciudad: String = "",
    val region: String = "",

    @SerialName("estado_adopcion")
    val estadoAdopcion: String = "en_adopcion",

    val likes: Int? = 0
)