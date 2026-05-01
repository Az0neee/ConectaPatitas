package com.example.conectapatitas.data.repository

import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mensaje
import com.example.conectapatitas.data.supabase
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

class ChatRepository {

    /**
     * Obtiene todas las conversaciones de un usuario
     */
    suspend fun obtenerConversaciones(usuarioId: String): List<Conversacion> =
        suspendCancellableCoroutine { continuation ->
            kotlinx.coroutines.runBlocking {
                try {
                    val response = supabase.postgrest.from("conversaciones")
                        .select {
                            filter {
                                or {
                                    eq("usuario1_id", usuarioId)
                                    eq("usuario2_id", usuarioId)
                                }
                            }
                        }
                        .decodeList<Conversacion>()
                    continuation.resume(response)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continuation.resume(emptyList())
                }
            }
        }

    /**
     * Obtiene todos los mensajes de una conversación ordenados por fecha
     */
    suspend fun obtenerMensajes(conversacionId: String): List<Mensaje> =
        suspendCancellableCoroutine { continuation ->
            kotlinx.coroutines.runBlocking {
                try {
                    val response = supabase.postgrest.from("mensajes")
                        .select {
                            filter { eq("conversacion_id", conversacionId) }
                            order { ascending("created_at") }
                        }
                        .decodeList<Mensaje>()
                    continuation.resume(response)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continuation.resume(emptyList())
                }
            }
        }

    /**
     * Envía un nuevo mensaje
     */
    suspend fun enviarMensaje(
        conversacionId: String,
        emisorId: String,
        contenido: String
    ): Boolean = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                val mensajeId = UUID.randomUUID().toString()
                val timestamp = System.currentTimeMillis()

                supabase.postgrest.from("mensajes").insert(
                    mapOf(
                        "id" to mensajeId,
                        "conversacion_id" to conversacionId,
                        "emisor_id" to emisorId,
                        "contenido" to contenido,
                        "leido" to false,
                        "created_at" to java.time.Instant.now().toString()
                    )
                )
                continuation.resume(true)
            } catch (e: Exception) {
                e.printStackTrace()
                continuation.resume(false)
            }
        }
    }

    /**
     * Crea o recupera una conversación entre dos usuarios para una mascota
     */
    suspend fun obtenerOCrearConversacion(
        mascotaId: String,
        usuario1Id: String,
        usuario2Id: String
    ): String = suspendCancellableCoroutine { continuation ->
        kotlinx.coroutines.runBlocking {
            try {
                // Buscar si ya existe una conversación
                val existing = supabase.postgrest.from("conversaciones")
                    .select {
                        filter {
                            eq("mascota_id", mascotaId)
                            or {
                                eq("usuario1_id", usuario1Id)
                                eq("usuario2_id", usuario1Id)
                            }
                        }
                    }
                    .decodeSingle<Conversacion>()

                continuation.resume(existing.id)
            } catch (e: Exception) {
                // No existe, crear nueva
                try {
                    val conversacionId = UUID.randomUUID().toString()
                    supabase.postgrest.from("conversaciones").insert(
                        mapOf(
                            "id" to conversacionId,
                            "mascota_id" to mascotaId,
                            "usuario1_id" to usuario1Id,
                            "usuario2_id" to usuario2Id,
                            "ultimo_mensaje" to "",
                            "ultima_actualizacion" to java.time.Instant.now().toString()
                        )
                    )
                    continuation.resume(conversacionId)
                } catch (e2: Exception) {
                    e2.printStackTrace()
                    continuation.resume("")
                }
            }
        }
    }

    /**
     * Escucha mensajes en tiempo real usando Supabase Realtime
     */
    fun escucharMensajes(conversacionId: String): Flow<Mensaje> = callbackFlow {
        val channel = supabase.channel("realtime:mensajes") {
            filter("mensajes", "conversacion_id", "eq", conversacionId)
        }

        channel.subscribe { message ->
            when (message) {
                is io.github.jan.supabase.realtime.PostgresChangeFilterType.POSTGRES_CHANGES -> {
                    // Nuevo mensaje insertado
                    val nuevaData = message.newRecord
                    trySend(nuevaData.decode<Mensaje>())
                }
                else -> {}
            }
        }

        awaitClose {
            channel.unsubscribe()
        }
    }

    /**
     * Escucha cambios en las conversaciones (último mensaje)
     */
    fun escucharConversaciones(usuarioId: String): Flow<Conversacion> = callbackFlow {
        val channel = supabase.channel("realtime:conversaciones") {
            filter("conversaciones", "usuario1_id", "eq", usuarioId)
        }

        channel.subscribe { message ->
            when (message) {
                is io.github.jan.supabase.realtime.PostgresChangeFilterType.POSTGRES_CHANGES -> {
                    val nuevaData = message.newRecord
                    trySend(nuevaData.decode<Conversacion>())
                }
                else -> {}
            }
        }

        awaitClose {
            channel.unsubscribe()
        }
    }

    /**
     * Marca un mensaje como leído
     */
    suspend fun marcarMensajeLeido(mensajeId: String): Boolean =
        suspendCancellableCoroutine { continuation ->
            kotlinx.coroutines.runBlocking {
                try {
                    supabase.postgrest.from("mensajes")
                        .update({ eq("id", mensajeId) }) {
                            set("leido", true)
                        }
                    continuation.resume(true)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continuation.resume(false)
                }
            }
        }

    /**
     * Obtiene los datos del usuario por ID (para mostrar nombre en el chat)
     */
    suspend fun obtenerUsuarioPorId(usuarioId: String): Map<String, Any>? =
        suspendCancellableCoroutine { continuation ->
            kotlinx.coroutines.runBlocking {
                try {
                    val response = supabase.postgrest.from("usuarios")
                        .select { filter { eq("id", usuarioId) } }
                        .decodeSingle<Map<String, Any>>()
                    continuation.resume(response)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continuation.resume(null)
                }
            }
        }

    /**
     * Obtiene los datos de la mascota por ID (para mostrar en el chat)
     */
    suspend fun obtenerMascotaPorId(mascotaId: String): Map<String, Any>? =
        suspendCancellableCoroutine { continuation ->
            kotlinx.coroutines.runBlocking {
                try {
                    val response = supabase.postgrest.from("mascotas")
                        .select { filter { eq("id", mascotaId) } }
                        .decodeSingle<Map<String, Any>>()
                    continuation.resume(response)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continuation.resume(null)
                }
            }
        }
}
