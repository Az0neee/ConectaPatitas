package com.example.conectapatitas.data.repository

import android.net.Uri
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.supabase
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SupabaseMascotaRepository {

    suspend fun publicarMascota(
        nombre: String,
        especie: String,
        raza: String,
        region: String,
        ciudad: String,
        descripcion: String,
        fotoUri: Uri?
    ): Boolean = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                val userId = supabase.auth.currentUserOrNull()?.id ?: return@runBlocking continuation.resume(false)
                val idMascota = UUID.randomUUID().toString()
                var urlFinalImagen = ""

                // 1. SUBIR FOTO A STORAGE
                if (fotoUri != null) {
                    val storage = supabase.storage.from("mascotas-fotos")
                    val fileName = "$idMascota.jpg"

                    // Leer el contenido del Uri
                    val inputStream = fotoUri.let { uri ->
                        when {
                            uri.scheme == "content" -> {
                                val context = android.app.ApplicationProvider.getApplicationContext<android.content.Context>()
                                context.contentResolver.openInputStream(uri)
                            }
                            uri.scheme == "file" -> java.io.FileInputStream(uri.path!!)
                            else -> null
                        }
                    }

                    if (inputStream != null) {
                        val bytes = inputStream.readBytes()
                        storage.upload(fileName, bytes)
                        urlFinalImagen = storage.publicUrl(fileName)
                    }
                    inputStream?.close()
                }

                // 2. GUARDAR DATOS EN POSTGREST
                val mascotaData = mapOf(
                    "id" to idMascota,
                    "nombre" to nombre,
                    "especie" to especie,
                    "raza" to raza,
                    "region" to region,
                    "ciudad" to ciudad,
                    "descripcion" to descripcion,
                    "id_publicador" to userId,
                    "fotos_url" to (if (urlFinalImagen.isNotEmpty()) listOf(urlFinalImagen) else emptyList<String>()),
                    "likes" to 0,
                    "estado_adopcion" to "disponible"
                )

                supabase.postgrest.from("mascotas").insert(mascotaData)
                continuation.resume(true)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(false)
            }
        }
    }

    suspend fun obtenerTodasLasMascotas(): List<Mascota> = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                val response = supabase.postgrest.from("mascotas")
                    .select()
                    .decodeList<Mascota>()
                continuation.resume(response)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(emptyList())
            }
        }
    }

    suspend fun obtenerMascotaPorId(id: String): Mascota? = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                val response = supabase.postgrest.from("mascotas")
                    .select { filter { eq("id", id) } }
                    .decodeSingle<Mascota>()
                continuation.resume(response)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(null)
            }
        }
    }

    suspend fun obtenerMascotasPorCiudad(ciudad: String): List<Mascota> = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                val response = supabase.postgrest.from("mascotas")
                    .select { filter { eq("ciudad", ciudad) } }
                    .decodeList<Mascota>()
                continuation.resume(response)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(emptyList())
            }
        }
    }

    suspend fun darLike(mascotaId: String): Boolean = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                // Obtener likes actuales
                val mascota = supabase.postgrest.from("mascotas")
                    .select { filter { eq("id", mascotaId) } }
                    .decodeSingle<Mascota>()

                val nuevosLikes = (mascota.likes ?: 0) + 1

                supabase.postgrest.from("mascotas")
                    .update({ eq("id", mascotaId) }) {
                        set("likes", nuevosLikes)
                    }
                continuation.resume(true)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(false)
            }
        }
    }
}
