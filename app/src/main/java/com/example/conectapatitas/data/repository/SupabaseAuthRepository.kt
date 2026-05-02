package com.example.conectapatitas.data.repository

import com.example.conectapatitas.data.network.SupabaseClient.supabase
import com.example.conectapatitas.data.model.Mascota // Importamos Mascota para leer las fotos
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// --- NUEVA IMPORTACIÓN PARA EL CÓDIGO DE 6 DÍGITOS ---
import io.github.jan.supabase.gotrue.OtpType

// 1. CREAMOS ESTA CLASE PARA EVITAR EL ERROR DE "Map<String, Any>" AL LEER EL PERFIL
@Serializable
data class PerfilData(
    val nombre: String? = null,
    val biografia: String? = null,
    val ciudad: String? = null,
    val region: String? = null
)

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
                // Le pasamos el nombre al Trigger SQL
                data = buildJsonObject {
                    put("nombre", nombre)
                }
            }

            // 2. Guardar el resto de los datos en la tabla pública 'perfiles'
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
                true
            } else {
                false
            }
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al registrar -> ${e.message}")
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
            println("DEBUG_AUTH: Error al iniciar sesión -> ${e.message}")
            e.printStackTrace()
            false
        }
    }

    fun usuarioActual() = supabase.auth.currentUserOrNull()

    suspend fun cerrarSesion() {
        try {
            supabase.auth.signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 2. ARREGLADO: Usamos PerfilData en lugar de Map<String, Any>
    suspend fun obtenerDatosUsuario(): Map<String, Any>? {
        val userId = usuarioActual()?.id ?: return null
        return try {
            val perfil = supabase.postgrest.from("perfiles")
                .select { filter { eq("id", userId) } }
                .decodeSingle<PerfilData>() // Descargamos seguro

            // Lo devolvemos como Map para no romper tu PantallaPerfil
            mapOf(
                "nombre" to (perfil.nombre ?: "Usuario"),
                "biografia" to (perfil.biografia ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31"),
                "ciudad" to (perfil.ciudad ?: ""),
                "region" to (perfil.region ?: "")
            )
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al obtener datos de perfil -> ${e.message}")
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

    // 3. ARREGLADO: Usamos Mascota en lugar de Map<String, Any>
    suspend fun obtenerFotosMisMascotas(): List<String> {
        val userId = usuarioActual()?.id ?: return emptyList()
        return try {
            val response = supabase.postgrest.from("mascotas")
                .select { filter { eq("id_publicador", userId) } }
                .decodeList<Mascota>() // Convertimos seguro

            // Extraemos solo las URLs válidas
            response.mapNotNull { it.fotoUrl }
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al obtener mis fotos -> ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

    // =========================================================
    // NUEVAS FUNCIONES PARA LA RECUPERACIÓN DE CONTRASEÑA
    // =========================================================

    suspend fun enviarCodigoRecuperacion(email: String): Boolean {
        return try {
            supabase.auth.resetPasswordForEmail(email)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun verificarCodigoYCambiarPassword(email: String, token: String, nuevaPassword: String): Boolean {
        return try {
            // 1. Verificamos el código de 6 dígitos ingresado (OTP)
            supabase.auth.verifyEmailOtp(
                type = OtpType.Email.RECOVERY, // <--- ¡AQUÍ ESTÁ LA SOLUCIÓN!
                email = email,
                token = token
            )
            // 2. Si el código es correcto, actualizamos inmediatamente a la nueva contraseña
            supabase.auth.modifyUser {
                password = nuevaPassword
            }
            true
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al verificar OTP o cambiar pass -> ${e.message}")
            e.printStackTrace()
            false
        }
    }
}