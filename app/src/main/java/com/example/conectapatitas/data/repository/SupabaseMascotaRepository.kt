package com.example.conectapatitas.data.repository

import android.content.Context
import android.net.Uri
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import java.util.UUID

class SupabaseMascotaRepository {

    suspend fun publicarMascota(
        context: Context,
        nombre: String,
        especie: String,
        raza: String,
        region: String,
        ciudad: String,
        descripcion: String,
        fotoUri: Uri?
    ): Boolean {
        return try {
            val userId = supabase.auth.currentUserOrNull()?.id ?: return false
            var urlFinalImagen: String? = null

            // 1. SUBIR FOTO A STORAGE
            if (fotoUri != null) {
                val storage = supabase.storage.from("mascotas-fotos")
                val fileName = "${UUID.randomUUID()}.jpg"

                // Abrimos el archivo, leemos los bytes y lo cerramos automáticamente de forma segura
                val bytes = context.contentResolver.openInputStream(fotoUri)?.use { it.readBytes() }

                if (bytes != null) {
                    storage.upload(fileName, bytes)
                    urlFinalImagen = storage.publicUrl(fileName)
                }
            }

            // 2. GUARDAR DATOS EN POSTGREST
            // Usamos la clase Mascota directamente. Esto soluciona el error de "Map<String, Any>"
            // Le pasamos un UUID nuevo para que la base de datos lo acepte sin problemas.
            val nuevaMascota = Mascota(
                id = UUID.randomUUID().toString(),
                idPublicador = userId,
                nombre = nombre,
                especie = especie,
                raza = raza,
                region = region,
                ciudad = ciudad,
                descripcion = descripcion,
                fotoUrl = urlFinalImagen,
                likes = 0,
                estadoAdopcion = "disponible"
            )

            // Insertamos el objeto directamente
            supabase.postgrest.from("mascotas").insert(nuevaMascota)
            true

        } catch (e: Exception) {
            // ¡Nuestra trampa de errores! Imprime la razón exacta en el Logcat
            println("DEBUG_MASCOTA: Fallo al publicar -> ${e.message}")
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerTodasLasMascotas(): List<Mascota> {
        return try {
            supabase.postgrest.from("mascotas")
                .select()
                .decodeList<Mascota>()
        } catch (e: Exception) {
            println("DEBUG_MASCOTA: Fallo al obtener -> ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun obtenerMascotaPorId(id: String): Mascota? {
        return try {
            supabase.postgrest.from("mascotas")
                .select { filter { eq("id", id) } }
                .decodeSingle<Mascota>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun obtenerMascotasPorCiudad(ciudad: String): List<Mascota> {
        return try {
            supabase.postgrest.from("mascotas")
                .select { filter { eq("ciudad", ciudad) } }
                .decodeList<Mascota>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun darLike(mascotaId: String): Boolean {
        return try {
            // 1. Obtener los likes actuales
            val mascota = obtenerMascotaPorId(mascotaId) ?: return false

            // ¡CORRECCIÓN AQUÍ! Usamos (mascota.likes ?: 0) para evitar el error nulo
            val nuevosLikes = (mascota.likes ?: 0) + 1

            // 2. Actualizar la tabla
            supabase.postgrest.from("mascotas").update(
                { set("likes", nuevosLikes) }
            ) {
                filter { eq("id", mascotaId) }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}