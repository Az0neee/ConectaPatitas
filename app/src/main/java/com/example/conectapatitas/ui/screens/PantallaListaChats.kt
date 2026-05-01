package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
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
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.repository.ChatRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListaChats(
    alSeleccionarChat: (Conversacion) -> Unit
) {
    val chatRepository = remember { ChatRepository() }
    var conversaciones by remember { mutableStateOf<List<Conversacion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var usuarioNombreCache by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(Unit) {
        conversaciones = chatRepository.obtenerConversaciones(
            com.example.conectapatitas.data.supabase.auth.currentUserOrNull()?.id ?: ""
        )
        cargando = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Chats",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        if (cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (conversaciones.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Aún no tienes chats. ¡Contacta a alguien para adoptar!",
                    color = Color.Gray,
                    modifier = Modifier.padding(32.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(conversaciones) { conversacion ->
                    ItemConversacion(
                        conversacion = conversacion,
                        onClick = { alSeleccionarChat(conversacion) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun ItemConversacion(
    conversacion: Conversacion,
    onClick: () -> Unit
) {
    var nombreOtroUsuario by remember { mutableStateOf("Cargando...") }
    var fotoMascota by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(conversacion.id) {
        val chatRepository = ChatRepository()

        // Obtener nombre del otro usuario
        val usuarioActualId = com.example.conectapatitas.data.supabase.auth.currentUserOrNull()?.id
        val otroUsuarioId = if (conversacion.usuario1Id == usuarioActualId) {
            conversacion.usuario2Id
        } else {
            conversacion.usuario1Id
        }

        val usuarioData = chatRepository.obtenerUsuarioPorId(otroUsuarioId)
        nombreOtroUsuario = usuarioData?.get("nombre") as? String ?: "Usuario"

        // Obtener foto de la mascota
        val mascotaData = chatRepository.obtenerMascotaPorId(conversacion.mascotaId)
        val fotosUrl = mascotaData?.get("fotos_url") as? List<String>
        fotoMascota = fotosUrl?.firstOrNull()
    }

    val horaFormateada = remember(conversacion.ultimaActualizacion) {
        formatTimestamp(conversacion.ultimaActualizacion)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Foto de la mascota o avatar
        if (fotoMascota != null) {
            AsyncImage(
                model = fotoMascota,
                contentDescription = "Foto mascota",
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.medium),
                error = {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.padding(12.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            )
        } else {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Información del chat
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = nombreOtroUsuario,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = conversacion.ultimoMensaje.ifEmpty { "Sin mensajes aún" },
                color = Color.Gray,
                fontSize = 14.sp,
                maxLines = 1
            )
        }

        // Hora
        Text(
            text = horaFormateada,
            color = Color.Gray,
            fontSize = 12.sp
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""

    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60000 -> "Ahora"
        diff < 3600000 -> "${diff / 60000}m"
        diff < 86400000 -> "${diff / 3600000}h"
        else -> {
            val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}
