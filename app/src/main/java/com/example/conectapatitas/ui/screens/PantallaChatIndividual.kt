package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.background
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaChatIndividual(
    conversacionId: String,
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

    val usuarioActualId = com.example.conectapatitas.data.supabase.auth.currentUserOrNull()?.id ?: ""

    // Cargar mensajes iniciales y datos
    LaunchedEffect(conversacionId) {
        mensajes = chatRepository.obtenerMensajes(conversacionId)

        // Obtener datos de la mascota
        val mascotaData = chatRepository.obtenerMascotaPorId(mascotaId)
        val fotosUrl = mascotaData?.get("fotos_url") as? List<String>
        fotoMascota = fotosUrl?.firstOrNull()

        // Obtener nombre del otro usuario
        val conversacionData = chatRepository.obtenerConversaciones(usuarioActualId)
            .find { it.id == conversacionId }

        if (conversacionData != null) {
            val otroUsuarioId = if (conversacionData.usuario1Id == usuarioActualId) {
                conversacionData.usuario2Id
            } else {
                conversacionData.usuario1Id
            }
            val usuarioData = chatRepository.obtenerUsuarioPorId(otroUsuarioId)
            usuarioNombre = usuarioData?.get("nombre") as? String ?: "Usuario"
        }
    }

    // Escuchar mensajes en tiempo real
    LaunchedEffect(conversacionId) {
        chatRepository.escucharMensajes(conversacionId).collect { nuevoMensaje ->
            if (nuevoMensaje.id !in mensajes.map { it.id }) {
                mensajes = mensajes + nuevoMensaje
                // Scroll al último mensaje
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
                        // Foto pequeña de la mascota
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
                        Column {
                            Text(
                                text = usuarioNombre,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = mensajeTexto,
                        onValueChange = { mensajeTexto = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        placeholder = { Text("Escribe un mensaje...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        maxLines = 4
                    )
                    IconButton(
                        onClick = {
                            if (mensajeTexto.isNotBlank()) {
                                coroutineScope.launch {
                                    chatRepository.enviarMensaje(
                                        conversacionId = conversacionId,
                                        emisorId = usuarioActualId,
                                        contenido = mensajeTexto.trim()
                                    )
                                    mensajeTexto = ""
                                }
                            }
                        },
                        enabled = mensajeTexto.isNotBlank()
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "Enviar",
                            tint = if (mensajeTexto.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Gray
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (mensajes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Inicia la conversación con ${usuarioNombre}",
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 8.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(mensajes, key = { it.id }) { mensaje ->
                    val esMiMensaje = mensaje.emisorId == usuarioActualId
                    BurbujaMensaje(
                        mensaje = mensaje,
                        esEnviado = esMiMensaje
                    )
                }
            }
        }
    }
}

@Composable
fun BurbujaMensaje(
    mensaje: Mensaje,
    esEnviado: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esEnviado) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (esEnviado) 12.dp else 4.dp,
                bottomEnd = if (esEnviado) 4.dp else 12.dp
            ),
            color = if (esEnviado) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = mensaje.contenido,
                    color = if (esEnviado) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatHoraMensaje(mensaje.timestamp),
                    color = if (esEnviado) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    },
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

private fun formatHoraMensaje(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
