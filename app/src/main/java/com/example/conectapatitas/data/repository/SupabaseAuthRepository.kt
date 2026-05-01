package com.example.conectapatitas.data.repository

// Asegúrate de que esta importación apunte al archivo SupabaseClient que creamos en el paso anterior
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseAuthRepository {

    suspend fun registrarUsuarioCompleto(
        email: String,
        pass: String,
        nombre: String,
        telefono: String,
        region: String,
        ciudad: String
    ): Boolean {
        return try {
            // 1. Crear cuenta en Supabase Auth
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = pass
                // Le pasamos el nombre al Trigger SQL para que lo inserte automáticamente
                data = buildJsonObject {
                    put("nombre", nombre)
                }
            }

            // 2. Guardar el resto de los datos en la tabla pública 'perfiles'
            // Esperamos a tener el ID del usuario recién creado
            val userId = supabase.auth.currentUserOrNull()?.id
            if (userId != null) {
                supabase.postgrest.from("perfiles").update(
                    {
                        set("telefono", telefono)
                        set("region", region)
                        set("ciudad", ciudad)
                        set("biografia", "Amante de los animales \uD83D\uDC36\uD83D\uDC31")
                    }
                ) {
                    filter { eq("id", userId) }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun iniciarSesion(email: String, pass: String): Boolean {
        return try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = pass
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun usuarioActual() = supabase.auth.currentUserOrNull()

    // Transformado a suspend fun porque el signOut de Supabase es asíncrono
    suspend fun cerrarSesion() {
        try {
            supabase.auth.signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun obtenerDatosUsuario(): Map<String, Any>? {
        val userId = usuarioActual()?.id ?: return null
        return try {
            supabase.postgrest.from("perfiles")
                .select { filter { eq("id", userId) } }
                .decodeSingle<Map<String, Any>>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun actualizarBiografia(nuevaBio: String): Boolean {
        val userId = usuarioActual()?.id ?: return false
        return try {
            supabase.postgrest.from("perfiles").update(
                { set("biografia", nuevaBio) }
            ) {
                filter { eq("id", userId) }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun actualizarNombre(nuevoNombre: String): Boolean {
        val userId = usuarioActual()?.id ?: return false
        return try {
            supabase.postgrest.from("perfiles").update(
                { set("nombre", nuevoNombre) }
            ) {
                filter { eq("id", userId) }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerFotosMisMascotas(): List<String> {
        val userId = usuarioActual()?.id ?: return emptyList()
        return try {
            // Buscamos en la tabla 'mascotas' donde el 'usuario_id' sea el nuestro
            val response = supabase.postgrest.from("mascotas")
                .select { filter { eq("usuario_id", userId) } }
                .decodeList<Map<String, Any>>()

            // Mapeamos para obtener solo la lista de URLs (asumiendo formato String)
            response.mapNotNull { it["foto_url"] as? String }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}