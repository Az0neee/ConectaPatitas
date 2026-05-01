package com.example.conectapatitas.data.repository

import android.content.Context
import android.net.Uri
import com.example.conectapatitas.data.model.Mascota
// Importamos la conexión oficial que creamos en SupabaseClient
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import java.util.UUID

class SupabaseMascotaRepository {

    // Añadimos 'context: Context' como parámetro para poder leer el archivo de la foto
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
            val mascotaData = mapOf(
                "nombre" to nombre,
                "especie" to especie,
                "raza" to raza,
                "region" to region,
                "ciudad" to ciudad,
                "descripcion" to descripcion,
                "id_publicador" to userId,
                "foto_url" to urlFinalImagen, // Guardamos la URL como String
                "likes" to 0,
                "estado_adopcion" to "disponible"
            )

            // Insertamos los datos. El ID de la mascota lo genera la base de datos automáticamente
            supabase.postgrest.from("mascotas").insert(mascotaData)
            true
        } catch (e: Exception) {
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
            val nuevosLikes = (mascota.likes ?: 0) + 1

            // 2. Actualizar la tabla con la sintaxis correcta de Supabase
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