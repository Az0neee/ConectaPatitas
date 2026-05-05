package com.example.conectapatitas.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.util.UUID

@Serializable
data class FavoritoBD(
    val id: String? = null,
    @SerialName("usuario_id") val usuarioId: String? = null,
    @SerialName("mascota_id") val mascotaId: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null
)

@Serializable
data class NuevoFavorito(
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("mascota_id") val mascotaId: String
)

@Serializable
data class ActualizarMascotaLikes(
    val likes: Int
)

@Serializable
data class ActualizarEstadoMascota(
    @SerialName("estado_adopcion") val estadoAdopcion: String
)

@Serializable
data class ActualizarMascotaCompleta(
    val nombre: String,
    val especie: String,
    val raza: String,
    @SerialName("edad_meses") val edadMeses: Int?,
    val region: String,
    val ciudad: String,
    val descripcion: String,
    @SerialName("estado_adopcion") val estadoAdopcion: String
)

class SupabaseMascotaRepository {

    private fun comprimirImagen(context: Context, uri: Uri): ByteArray? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmapOriginal = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmapOriginal == null) return null

            val maxDimension = 1024f
            val width = bitmapOriginal.width
            val height = bitmapOriginal.height

            val scaledBitmap = if (width > maxDimension || height > maxDimension) {
                val scale = minOf(maxDimension / width, maxDimension / height)
                val matrix = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(bitmapOriginal, 0, 0, width, height, matrix, true)
            } else {
                bitmapOriginal
            }

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            outputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun publicarMascota(
        context: Context,
        nombre: String,
        especie: String,
        raza: String,
        edadMeses: Int?,
        region: String,
        ciudad: String,
        descripcion: String,
        fotosUris: List<Uri>
    ): Boolean {
        return try {
            val userId = supabase.auth.currentUserOrNull()?.id ?: return false
            val urlsFinales = mutableListOf<String>()

            val storage = supabase.storage.from("mascotas-fotos")

            for (uri in fotosUris) {
                val bytesComprimidos = comprimirImagen(context, uri)
                if (bytesComprimidos != null) {
                    val fileName = "${UUID.randomUUID()}.jpg"
                    storage.upload(fileName, bytesComprimidos)
                    urlsFinales.add(storage.publicUrl(fileName))
                }
            }

            val nuevaMascota = Mascota(
                id = UUID.randomUUID().toString(),
                idPublicador = userId,
                nombre = nombre,
                especie = especie,
                raza = raza,
                edadMeses = edadMeses,
                region = region,
                ciudad = ciudad,
                descripcion = descripcion,
                fotosUrl = urlsFinales,
                likes = 0,
                estadoAdopcion = "en_adopcion"
            )

            supabase.postgrest.from("mascotas").insert(nuevaMascota)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerTodasLasMascotas(): List<Mascota> {
        return try {
            supabase.postgrest.from("mascotas").select().decodeList<Mascota>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun obtenerMascotaPorId(id: String): Mascota? {
        return try {
            supabase.postgrest.from("mascotas").select { filter { eq("id", id) } }.decodeSingle<Mascota>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ==============================================================
    // NUEVO MOTOR: "setLike" (Orden explícita de cómo debe quedar)
    // ==============================================================
    suspend fun setLike(mascotaId: String, darLike: Boolean): Int? {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return null

        return try {
            val yaDioLike = verificarLike(mascotaId)

            // Solo hacemos cambios si hay una diferencia con la BD
            if (darLike && !yaDioLike) {
                val nuevoFav = NuevoFavorito(usuarioId = userId, mascotaId = mascotaId)
                supabase.postgrest.from("favoritos").insert(nuevoFav)
            } else if (!darLike && yaDioLike) {
                supabase.postgrest.from("favoritos").delete {
                    filter {
                        eq("usuario_id", userId)
                        eq("mascota_id", mascotaId)
                    }
                }
            }

            val todosLosLikes = supabase.postgrest.from("favoritos")
                .select { filter { eq("mascota_id", mascotaId) } }
                .decodeList<FavoritoBD>()

            val nuevoTotal = todosLosLikes.size

            val updateBody = ActualizarMascotaLikes(nuevoTotal)
            supabase.postgrest.from("mascotas").update(updateBody) {
                filter { eq("id", mascotaId) }
            }

            nuevoTotal
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun verificarLike(mascotaId: String): Boolean {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return false
        return try {
            val resultado = supabase.postgrest.from("favoritos")
                .select {
                    filter {
                        eq("usuario_id", userId)
                        eq("mascota_id", mascotaId)
                    }
                }.decodeList<FavoritoBD>()

            resultado.isNotEmpty()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun buscarMascotas(
        region: String? = null,
        ciudad: String? = null,
        especie: String? = null,
        raza: String? = null,
        edadMinMeses: Int? = null,
        edadMaxMeses: Int? = null
    ): List<Mascota> {
        return try {
            supabase.postgrest.from("mascotas")
                .select {
                    filter {
                        eq("estado_adopcion", "disponible")
                        region?.let { eq("region", it) }
                        ciudad?.let { eq("ciudad", it) }
                        especie?.let { eq("especie", it) }
                        raza?.let { eq("raza", it) }
                        edadMinMeses?.let { gte("edad_meses", it) }
                        edadMaxMeses?.let { lte("edad_meses", it) }
                    }
                }
                .decodeList<Mascota>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun actualizarEstadoAdopcion(mascotaId: String, nuevoEstado: String): Boolean {
        return try {
            val updateBody = ActualizarEstadoMascota(nuevoEstado)
            supabase.postgrest.from("mascotas").update(updateBody) {
                filter { eq("id", mascotaId) }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun actualizarMascota(mascota: Mascota): Boolean {
        return try {
            val updateBody = ActualizarMascotaCompleta(
                nombre = mascota.nombre,
                especie = mascota.especie,
                raza = mascota.raza,
                edadMeses = mascota.edadMeses,
                region = mascota.region,
                ciudad = mascota.ciudad,
                descripcion = mascota.descripcion,
                estadoAdopcion = mascota.estadoAdopcion
            )
            supabase.postgrest.from("mascotas").update(updateBody) {
                filter { eq("id", mascota.id) }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun buscarMascotasAvanzado(
        texto: String? = null,
        region: String? = null,
        ciudad: String? = null,
        especie: String? = null,
        raza: String? = null,
        edadMin: Int = 0,
        edadMax: Int? = null
    ): List<Mascota> {
        return try {
            println("DEBUG_SEARCH_MASCOTAS: texto=$texto, region=$region, ciudad=$ciudad, especie=$especie, raza=$raza, edadMin=$edadMin, edadMax=$edadMax")

            val resultados = supabase.postgrest.from("mascotas")
                .select {
                    filter {
                        eq("estado_adopcion", "disponible")
                        region?.let { ilike("region", "%${it}%") }
                        ciudad?.let { ilike("ciudad", "%${it}%") }
                        especie?.let { ilike("especie", "%${it}%") }
                        raza?.let { ilike("raza", "%${it}%") }
                        if (edadMin > 0) gte("edad_meses", edadMin)
                        edadMax?.let { lte("edad_meses", it) }
                        texto?.let {
                            or {
                                ilike("nombre", "%${it}%")
                                ilike("raza", "%${it}%")
                                ilike("especie", "%${it}%")
                            }
                        }
                    }
                }
                .decodeList<Mascota>()

            println("DEBUG_SEARCH_MASCOTAS: Encontradas ${resultados.size} mascotas")
            resultados
        } catch (e: Exception) {
            println("DEBUG_SEARCH_MASCOTAS: Error -> ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }
}