package com.example.conectapatitas.data.repository

import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mensaje
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord // Importación vital para arreglar el error
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class ChatRepository {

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
                }.decodeList<Conversacion>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun obtenerMensajes(chatId: String): List<Mensaje> {
        return try {
            supabase.postgrest.from("mensajes")
                .select {
                    filter { eq("chat_id", chatId) }
                    order(column = "creado_en", order = Order.ASCENDING)
                }.decodeList<Mensaje>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun enviarMensaje(chatId: String, emisorId: String, contenido: String): Boolean {
        return try {
            supabase.postgrest.from("mensajes").insert(
                mapOf(
                    "chat_id" to chatId,
                    "emisor_id" to emisorId,
                    "contenido" to contenido,
                    "leido" to false
                )
            )
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerOCrearConversacion(mascotaId: String, usuario1Id: String, usuario2Id: String): String {
        return try {
            val chatsDeMascota = supabase.postgrest.from("chats")
                .select { filter { eq("mascota_id", mascotaId) } }
                .decodeList<Conversacion>()

            // Corregido: Usamos los nombres en formato camelCase de la Data Class de Kotlin
            val chatExistente = chatsDeMascota.firstOrNull { chat ->
                (chat.usuario1Id == usuario1Id && chat.usuario2Id == usuario2Id) ||
                        (chat.usuario1Id == usuario2Id && chat.usuario2Id == usuario1Id)
            }

            if (chatExistente != null) return chatExistente.id

            val nuevoChat = mapOf(
                "mascota_id" to mascotaId,
                "usuario_1_id" to usuario1Id,
                "usuario_2_id" to usuario2Id
            )

            val resultadoInsert = supabase.postgrest.from("chats")
                .insert(nuevoChat) { select() }
                .decodeSingle<Conversacion>()

            resultadoInsert.id
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    fun escucharMensajes(chatId: String): Flow<Mensaje> = callbackFlow {
        val canal = supabase.channel("chat-$chatId")
        val cambios = canal.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "mensajes"
            filter = "chat_id=eq.$chatId"
        }

        val job = launch {
            cambios.collect { accion ->
                trySend(accion.decodeRecord<Mensaje>()) // El import de arriba soluciona este error
            }
        }

        // Corregido: subscribe() es una función suspendida, debe ir dentro de un launch
        launch { canal.subscribe() }

        awaitClose {
            launch { canal.unsubscribe() }
            job.cancel()
        }
    }

    fun escucharConversaciones(usuarioId: String): Flow<Conversacion> = callbackFlow {
        val canal = supabase.channel("mis-chats-$usuarioId")
        val cambios = canal.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "chats"
        }

        val job = launch {
            cambios.collect { accion ->
                val chatActualizado = accion.decodeRecord<Conversacion>()
                // Corregido: Usando camelCase
                if (chatActualizado.usuario1Id == usuarioId || chatActualizado.usuario2Id == usuarioId) {
                    trySend(chatActualizado)
                }
            }
        }

        launch { canal.subscribe() }

        awaitClose {
            launch { canal.unsubscribe() }
            job.cancel()
        }
    }

    suspend fun marcarMensajeLeido(mensajeId: String): Boolean {
        return try {
            supabase.postgrest.from("mensajes").update({ set("leido", true) }) { filter { eq("id", mensajeId) } }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun obtenerUsuarioPorId(usuarioId: String): Map<String, Any>? {
        return try {
            supabase.postgrest.from("perfiles").select { filter { eq("id", usuarioId) } }.decodeSingle<Map<String, Any>>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun obtenerMascotaPorId(mascotaId: String): Map<String, Any>? {
        return try {
            supabase.postgrest.from("mascotas").select { filter { eq("id", mascotaId) } }.decodeSingle<Map<String, Any>>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}