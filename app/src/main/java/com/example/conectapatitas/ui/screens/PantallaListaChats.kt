package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PantallaListaChats(
    alSeleccionarChat: (Conversacion) -> Unit
) {
    val chatRepository = remember { ChatRepository() }
    var conversaciones by remember { mutableStateOf<List<Conversacion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            val usuarioActualId = supabase.auth.currentUserOrNull()?.id ?: ""
            val nuevasConversaciones = chatRepository.obtenerConversaciones(usuarioActualId)
            
            // Only update if there are changes
            if (nuevasConversaciones.size != conversaciones.size || 
                nuevasConversaciones.any { newConv ->
                    conversaciones.none { it.id == newConv.id && 
                        it.ultimoMensaje == newConv.ultimoMensaje && 
                        it.noLeido == newConv.noLeido 
                    }
                }) {
                conversaciones = nuevasConversaciones
            }
            
            if (cargando) cargando = false
            delay(3000) // Refresh every 3 seconds
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        Text(
            text = "Chats   ",
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
        )

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (conversaciones.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aún no tienes chats. ¡Contacta a alguien para adoptar!", color = Color.Gray, modifier = Modifier.padding(32.dp))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(count = conversaciones.size) { index ->
                    val conversacion = conversaciones[index]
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
    var fotoAvatar by remember { mutableStateOf<String?>(null) }

    val usuarioActualId = supabase.auth.currentUserOrNull()?.id ?: ""

    LaunchedEffect(conversacion.id) {
        val chatRepository = ChatRepository()
        val otroUsuarioId = if (conversacion.usuario1Id == usuarioActualId) conversacion.usuario2Id else conversacion.usuario1Id

        val usuarioData = chatRepository.obtenerUsuarioPorId(otroUsuarioId)
        nombreOtroUsuario = usuarioData?.get("nombre") as? String ?: "Usuario"
        fotoAvatar = usuarioData?.get("avatar_url") as? String
    }

    val horaFormateada = remember(conversacion.ultimaActualizacion) {
        formatearFechaSupabase(conversacion.ultimaActualizacion ?: "")
    }

    // Lógica para detectar si hay un mensaje nuevo para mí
    val mensajeNoLeido = conversacion.noLeido && conversacion.ultimoRemitenteId != usuarioActualId

    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!fotoAvatar.isNullOrEmpty()) {
            AsyncImage(
                model = fotoAvatar,
                contentDescription = "Foto de perfil",
                modifier = Modifier.size(56.dp).clip(CircleShape)
            )
        } else {
            Surface(modifier = Modifier.size(56.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = nombreOtroUsuario, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = conversacion.ultimoMensaje ?: "Sin mensajes aún",
                color = if (mensajeNoLeido) MaterialTheme.colorScheme.onSurface else Color.Gray,
                fontWeight = if (mensajeNoLeido) FontWeight.Bold else FontWeight.Normal,
                fontSize = 15.sp,
                maxLines = 1
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = horaFormateada,
                color = if (mensajeNoLeido) MaterialTheme.colorScheme.primary else Color.Gray,
                fontWeight = if (mensajeNoLeido) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp
            )

            if (mensajeNoLeido) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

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
