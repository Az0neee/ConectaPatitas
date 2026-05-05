package com.example.conectapatitas.data.repository

import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mensaje
import com.example.conectapatitas.data.model.NuevoChat
import com.example.conectapatitas.data.model.NuevoMensaje
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ChatRepository {

    suspend fun obtenerOCrearConversacion(mascotaId: String, usuario1Id: String, usuario2Id: String): String {
        return try {
            val chatsExistentes = supabase.postgrest.from("chats")
                .select {
                    filter {
                        eq("mascota_id", mascotaId)
                        or {
                            and { eq("usuario_1_id", usuario1Id); eq("usuario_2_id", usuario2Id) }
                            and { eq("usuario_1_id", usuario2Id); eq("usuario_2_id", usuario1Id) }
                        }
                    }
                }.decodeList<Conversacion>()

            if (chatsExistentes.isNotEmpty()) {
                return chatsExistentes.first().id
            }

            val nuevoChat = NuevoChat(
                mascotaId = mascotaId,
                usuario1Id = usuario1Id,
                usuario2Id = usuario2Id
            )

            val chatCreado = supabase.postgrest.from("chats").insert(nuevoChat) {
                select()
            }.decodeSingle<Conversacion>()

            chatCreado.id
        } catch (e: Exception) {
            println("DEBUG_CHAT: Error al crear u obtener chat -> ${e.message}")
            e.printStackTrace()
            ""
        }
    }

    suspend fun enviarMensaje(chatId: String, contenido: String): Boolean {
        val miId = supabase.auth.currentUserOrNull()?.id ?: return false
        return try {
            val nuevoMsg = NuevoMensaje(
                chatId = chatId,
                remitenteId = miId,
                contenido = contenido
            )
            supabase.postgrest.from("mensajes").insert(nuevoMsg)

            // AQUÍ REGISTRAMOS QUIÉN ENVIÓ EL ÚLTIMO MENSAJE Y QUE NO ESTÁ LEÍDO
            val updateChat = buildJsonObject {
                put("ultimo_mensaje", contenido)
                put("ultimo_remitente_id", miId)
                put("no_leido", true)
            }
            supabase.postgrest.from("chats").update(updateChat) {
                filter { eq("id", chatId) }
            }

            true
        } catch (e: Exception) {
            println("DEBUG_CHAT: Error al enviar mensaje -> ${e.message}")
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerMensajes(chatId: String): List<Mensaje> {
        return try {
            supabase.postgrest.from("mensajes")
                .select {
                    filter { eq("chat_id", chatId) }
                    order("creado_en", Order.ASCENDING)
                }.decodeList<Mensaje>()
        } catch (e: Exception) {
            println("DEBUG_CHAT: Error al obtener mensajes -> ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun obtenerConversaciones(usuarioId: String): List<Conversacion> {
        return try {
            supabase.postgrest.from("chats")
                .select {
                    filter {
                        or {
                            eq("usuario_1_id", usuarioId)
                            eq("usuario_2_id", usuarioId)
                        }
                    }
                    order("ultima_actualizacion", Order.DESCENDING)
                }.decodeList<Conversacion>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // NUEVA FUNCIÓN PARA MARCAR MENSAJES COMO LEÍDOS
    suspend fun marcarComoLeido(chatId: String) {
        try {
            val updateChat = buildJsonObject { put("no_leido", false) }
            supabase.postgrest.from("chats").update(updateChat) { filter { eq("id", chatId) } }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun obtenerUsuarioPorId(usuarioId: String): Map<String, Any>? {
        return try {
            supabase.postgrest.from("perfiles")
                .select { filter { eq("id", usuarioId) } }
                .decodeSingleOrNull<Map<String, kotlinx.serialization.json.JsonElement>>()?.let { jsonMap ->
                    mapOf<String, Any>(
                        "id" to usuarioId,
                        "nombre" to (jsonMap["nombre"]?.toString()?.replace("\"", "") ?: "Usuario"),
                        "avatar_url" to (jsonMap["avatar_url"]?.toString()?.replace("\"", "") ?: ""),
                        "username" to (jsonMap["username"]?.toString()?.replace("\"", "") ?: ""),
                        "ciudad" to (jsonMap["ciudad"]?.toString()?.replace("\"", "") ?: ""),
                        "region" to (jsonMap["region"]?.toString()?.replace("\"", "") ?: ""),
                        "biografia" to (jsonMap["biografia"]?.toString()?.replace("\"", "") ?: "")
                    )
                }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun enviarDenuncia(reportanteId: String, reportadoId: String, razon: String, detalles: String): Boolean {
        return try {
            supabase.postgrest.from("denuncias")
                .insert(mapOf(
                    "reportante_id" to reportanteId,
                    "reportado_id" to reportadoId,
                    "razon" to razon,
                    "detalles" to detalles,
                    "fecha" to java.time.LocalDate.now().toString()
                ))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerMascotaPorId(mascotaId: String): Map<String, Any>? {
        if (mascotaId.isBlank()) return null
        return try {
            supabase.postgrest.from("mascotas")
                .select { filter { eq("id", mascotaId) } }
                .decodeSingleOrNull<Map<String, kotlinx.serialization.json.JsonElement>>()?.let { jsonMap ->
                    val fotosArray = jsonMap["fotos_url"]?.let { it as? kotlinx.serialization.json.JsonArray }
                    val primeraFoto = fotosArray?.firstOrNull()?.toString()?.replace("\"", "") ?: ""

                    mapOf<String, Any>(
                        "foto_url" to primeraFoto
                    )
                }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun obtenerOCrearConversacion(usuario1Id: String, usuario2Id: String): Conversacion? {
        return try {
            // Buscar conversación existente
            val chatsExistentes = supabase.postgrest.from("chats")
                .select {
                    filter {
                        or {
                            and { eq("usuario_1_id", usuario1Id); eq("usuario_2_id", usuario2Id) }
                            and { eq("usuario_1_id", usuario2Id); eq("usuario_2_id", usuario1Id) }
                        }
                    }
                }.decodeList<Conversacion>()

            if (chatsExistentes.isNotEmpty()) {
                return chatsExistentes.first()
            }

            // Crear nueva conversación (sin mascota_id para chats de usuario a usuario)
            val nuevoChat = NuevoChat(
                usuario1Id = usuario1Id,
                usuario2Id = usuario2Id
            )
            supabase.postgrest.from("chats").insert(nuevoChat) {
                select()
            }.decodeSingleOrNull<Conversacion>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun obtenerUsuarioPorUsername(username: String): Map<String, Any>? {
        return try {
            val resultado = supabase.postgrest.from("perfiles")
                .select {
                    filter {
                        eq("username", username)
                    }
                }.decodeList<Map<String, Any>>()
            resultado.firstOrNull()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}