package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
// Importaciones clave de Supabase
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListaChats(
    alSeleccionarChat: (Conversacion) -> Unit
) {
    val chatRepository = remember { ChatRepository() }
    var conversaciones by remember { mutableStateOf<List<Conversacion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        // Corrección de la llamada a la ruta de Auth
        val usuarioActualId = supabase.auth.currentUserOrNull()?.id ?: ""
        conversaciones = chatRepository.obtenerConversaciones(usuarioActualId)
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
        val usuarioActualId = supabase.auth.currentUserOrNull()?.id

        val otroUsuarioId = if (conversacion.usuario1Id == usuarioActualId) {
            conversacion.usuario2Id
        } else {
            conversacion.usuario1Id
        }

        val usuarioData = chatRepository.obtenerUsuarioPorId(otroUsuarioId)
        nombreOtroUsuario = usuarioData?.get("nombre") as? String ?: "Usuario"

        // Protegido contra nulos y consultando la columna 'foto_url' (String)
        val mascotaData = chatRepository.obtenerMascotaPorId(conversacion.mascotaId ?: "")
        fotoMascota = mascotaData?.get("foto_url") as? String
    }

    // Usamos el nuevo formateador que lee Strings en formato ISO
    val horaFormateada = remember(conversacion.ultimaActualizacion) {
        formatearFechaSupabase(conversacion.ultimaActualizacion)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Manejo correcto de la imagen o ícono por defecto
        if (!fotoMascota.isNullOrEmpty()) {
            AsyncImage(
                model = fotoMascota,
                contentDescription = "Foto mascota",
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.medium)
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

// Nueva función que reemplaza formatTimestamp para leer las fechas de Supabase
private fun formatearFechaSupabase(fechaIso: String): String {
    if (fechaIso.isBlank()) return ""
    return try {
        val instant = Instant.parse(fechaIso)
        val now = Instant.now()
        val diff = Duration.between(instant, now).toMillis()

        when {
            diff < 60000 -> "Ahora"
            diff < 3600000 -> "${diff / 60000}m"
            diff < 86400000 -> "${diff / 3600000}h"
            else -> {
                val formatter = DateTimeFormatter.ofPattern("dd/MM").withZone(ZoneId.systemDefault())
                formatter.format(instant)
            }
        }
    } catch (e: Exception) {
        "00:00"
    }
}