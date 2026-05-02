package com.example.conectapatitas.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import com.example.conectapatitas.data.model.Mascota
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
// IMPORTACIÓN PARA SUBIR FOTOS
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.gotrue.OtpType
import java.io.ByteArrayOutputStream

// 1. AÑADIMOS EL AVATAR A LA CLASE DE LECTURA
@Serializable
data class PerfilData(
    val nombre: String? = null,
    val biografia: String? = null,
    val ciudad: String? = null,
    val region: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null // Añadido para la foto
)

class SupabaseAuthRepository {

    // =========================================================
    // COMPRESOR DE IMÁGENES PARA PERFIL
    // =========================================================
    private fun comprimirAvatar(context: Context, uri: Uri): ByteArray? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmapOriginal = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmapOriginal == null) return null

            // Reducimos al tamaño ideal para un avatar (512px)
            val maxDimension = 512f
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
            // Formato JPEG al 70% para ahorrar muchísimo espacio sin perder calidad visual
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            outputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun registrarUsuarioCompleto(
        email: String,
        pass: String,
        nombre: String,
        telefono: String,
        region: String,
        ciudad: String
    ): Boolean {
        return try {
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = pass
                data = buildJsonObject {
                    put("nombre", nombre)
                }
            }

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

    suspend fun obtenerDatosUsuario(): Map<String, Any>? {
        val userId = usuarioActual()?.id ?: return null
        return try {
            val perfil = supabase.postgrest.from("perfiles")
                .select { filter { eq("id", userId) } }
                .decodeSingle<PerfilData>()

            // Devolvemos los datos, incluyendo la foto de perfil
            mapOf(
                "nombre" to (perfil.nombre ?: "Usuario"),
                "biografia" to (perfil.biografia ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31"),
                "ciudad" to (perfil.ciudad ?: ""),
                "region" to (perfil.region ?: ""),
                "avatar_url" to (perfil.avatarUrl ?: "") // Añadido para mostrar en el perfil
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

    suspend fun obtenerFotosMisMascotas(): List<String> {
        val userId = usuarioActual()?.id ?: return emptyList()
        return try {
            val response = supabase.postgrest.from("mascotas")
                .select { filter { eq("id_publicador", userId) } }
                .decodeList<Mascota>()

            response.mapNotNull { it.fotosUrl.firstOrNull() }
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al obtener mis fotos -> ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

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
            supabase.auth.verifyEmailOtp(
                type = OtpType.Email.RECOVERY,
                email = email,
                token = token
            )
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

    // =========================================================
    // NUEVAS FUNCIONES: SEGURIDAD Y FOTO DE PERFIL
    // =========================================================

    suspend fun actualizarContrasena(nuevaContrasena: String): Boolean {
        return try {
            // Supabase permite actualizar la contraseña del usuario logueado directamente
            supabase.auth.modifyUser {
                password = nuevaContrasena
            }
            true
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al cambiar contraseña -> ${e.message}")
            e.printStackTrace()
            false
        }
    }

    suspend fun subirFotoPerfil(context: Context, uri: Uri): String? {
        return try {
            val userId = supabase.auth.currentUserOrNull()?.id ?: return null

            // USAMOS EL COMPRESOR AQUÍ PARA AHORRAR ESPACIO
            val bytesComprimidos = comprimirAvatar(context, uri) ?: return null

            // IMPORTANTE: Asegúrate de tener creado un bucket llamado "avatares" en Supabase Storage
            val storage = supabase.storage.from("avatares")
            val fileName = "${userId}.jpg" // Sobreescribe la foto anterior si ya tenía una

            storage.upload(fileName, bytesComprimidos, upsert = true)
            val urlPublica = storage.publicUrl(fileName)

            // Actualizamos la URL en tu tabla "perfiles" usando JSON seguro
            val updateBody = buildJsonObject {
                put("avatar_url", urlPublica)
            }
            supabase.postgrest.from("perfiles").update(updateBody) { filter { eq("id", userId) } }

            return urlPublica
        } catch (e: Exception) {
            println("DEBUG_AUTH: Error al subir avatar -> ${e.message}")
            e.printStackTrace()
            null
        }
    }
}