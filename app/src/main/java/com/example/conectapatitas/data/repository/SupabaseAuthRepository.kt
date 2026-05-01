package com.example.conectapatitas.data.repository

import com.example.conectapatitas.data.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SupabaseAuthRepository {

    suspend fun registrarUsuarioCompleto(
        email: String,
        pass: String,
        nombre: String,
        telefono: String,
        region: String,
        ciudad: String
    ): Boolean = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                // 1. Crear cuenta en Supabase Auth
                val result = supabase.auth.signUpWith(email, pass)
                val userId = result.user?.id

                // 2. Guardar datos en tabla 'usuarios'
                if (userId != null) {
                    supabase.postgrest.from("usuarios").insert(
                        mapOf(
                            "id" to userId,
                            "nombre" to nombre,
                            "email" to email,
                            "telefono" to telefono,
                            "region" to region,
                            "ciudad" to ciudad,
                            "biografia" to "Amante de los animales 🐶🐱"
                        )
                    )
                }
                continuation.resume(true)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(false)
            }
        }
    }

    suspend fun iniciarSesion(email: String, pass: String): Boolean = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                supabase.auth.signInWith(email, pass)
                continuation.resume(true)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(false)
            }
        }
    }

    fun usuarioActual() = supabase.auth.currentUserOrNull()

    fun cerrarSesion() {
        kotlinx.coroutines.runBlocking {
            supabase.auth.signOut()
        }
    }

    suspend fun obtenerDatosUsuario(): Map<String, Any>? {
        val userId = usuarioActual()?.id ?: return null
        return try {
            val response = supabase.postgrest.from("usuarios")
                .select { filter { eq("id", userId) } }
                .decodeSingle<Map<String, Any>>()
            response
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun actualizarBiografia(nuevaBio: String): Boolean {
        val userId = usuarioActual()?.id ?: return false
        return try {
            supabase.postgrest.from("usuarios")
                .update({ eq("id", userId) }) {
                    set("biografia", nuevaBio)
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
            supabase.postgrest.from("usuarios")
                .update({ eq("id", userId) }) {
                    set("nombre", nuevoNombre)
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
            val response = supabase.postgrest.from("mascotas")
                .select { filter { eq("id_publicador", userId) } }
                .decodeList<Map<String, Any>>()

            response.mapNotNull { it["fotos_url"] as? List<String> }
                .mapNotNull { it.firstOrNull() }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
