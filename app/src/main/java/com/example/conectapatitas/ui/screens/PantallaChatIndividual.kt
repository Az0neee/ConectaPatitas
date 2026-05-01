package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mensaje
import com.example.conectapatitas.data.repository.ChatRepository
// IMPORTACIÓN CLAVE:
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaChatIndividual(
    chatId: String, // Cambiado de 'conversacionId' a 'chatId' para que coincida con PantallaPrincipal
    mascotaId: String,
    onVolver: () -> Unit
) {
    val chatRepository = remember { ChatRepository() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var mensajes by remember { mutableStateOf<List<Mensaje>>(emptyList()) }
    var mensajeTexto by remember { mutableStateOf("") }
    var usuarioNombre by remember { mutableStateOf("Usuario") }
    var fotoMascota by remember { mutableStateOf<String?>(null) }

    // Usamos la importación correcta de supabase
    val usuarioActualId = supabase.auth.currentUserOrNull()?.id ?: ""

    // Cargar mensajes iniciales y datos
    LaunchedEffect(chatId) {
        mensajes = chatRepository.obtenerMensajes(chatId)

        // Obtener datos de la mascota (En Supabase la columna es 'foto_url' como String)
        val mascotaData = chatRepository.obtenerMascotaPorId(mascotaId)
        fotoMascota = mascotaData?.get("foto_url") as? String

        // Obtener nombre del otro usuario
        val conversaciones = chatRepository.obtenerConversaciones(usuarioActualId)
        val estaConversacion = conversaciones.find { it.id == chatId }

        if (estaConversacion != null) {
            val otroUsuarioId = if (estaConversacion.usuario1Id == usuarioActualId) {
                estaConversacion.usuario2Id
            } else {
                estaConversacion.usuario1Id
            }
            val usuarioData = chatRepository.obtenerUsuarioPorId(otroUsuarioId)
            usuarioNombre = usuarioData?.get("nombre") as? String ?: "Usuario"
        }
    }

    // Escuchar mensajes en tiempo real
    LaunchedEffect(chatId) {
        chatRepository.escucharMensajes(chatId).collect { nuevoMensaje ->
            if (nuevoMensaje.id !in mensajes.map { it.id }) {
                mensajes = mensajes + nuevoMensaje
                if (mensajes.isNotEmpty()) {
                    listState.animateScrollToItem(mensajes.lastIndex)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (fotoMascota != null) {
                            AsyncImage(
                                model = fotoMascota,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = usuarioNombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = mensajeTexto,
                        onValueChange = { mensajeTexto = it },
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        placeholder = { Text("Escribe un mensaje...") }
                    )
                    IconButton(
                        onClick = {
                            if (mensajeTexto.isNotBlank()) {
                                coroutineScope.launch {
                                    chatRepository.enviarMensaje(
                                        chatId = chatId, // Usando chatId
                                        emisorId = usuarioActualId,
                                        contenido = mensajeTexto.trim()
                                    )
                                    mensajeTexto = ""
                                }
                            }
                        },
                        enabled = mensajeTexto.isNotBlank()
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Enviar")
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 8.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(mensajes, key = { it.id }) { mensaje ->
                val esMiMensaje = mensaje.emisorId == usuarioActualId
                BurbujaMensaje(mensaje = mensaje, esEnviado = esMiMensaje)
            }
        }
    }
}

@Composable
fun BurbujaMensaje(mensaje: Mensaje, esEnviado: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esEnviado) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 12.dp, topEnd = 12.dp,
                bottomStart = if (esEnviado) 12.dp else 4.dp,
                bottomEnd = if (esEnviado) 4.dp else 12.dp
            ),
            color = if (esEnviado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = mensaje.contenido, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(4.dp))
                // Cambiado para manejar el String ISO de Supabase
                Text(
                    text = formatHoraMensaje(mensaje.timestamp),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// NUEVA FUNCIÓN DE FORMATEO (Arregla el error String vs Long)
private fun formatHoraMensaje(fechaIso: String): String {
    if (fechaIso.isBlank()) return ""
    return try {
        val instant = Instant.parse(fechaIso)
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    } catch (e: Exception) {
        ""
    }
}