package com.example.conectapatitas.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mensaje
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import com.example.conectapatitas.data.repository.ChatRepository
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaChat(
    conversacion: Conversacion,
    onVolver: () -> Unit,
    onVerPerfil: (String) -> Unit = {}
) {
    val chatRepository = remember { ChatRepository() }
    var mensajes by remember { mutableStateOf<List<Mensaje>>(emptyList()) }
    var textoMensaje by remember { mutableStateOf("") }

    var nombreOtroUsuario by remember { mutableStateOf("Cargando...") }
    var avatarOtroUsuario by remember { mutableStateOf<String?>(null) }

    var enviando by remember { mutableStateOf(false) }
    var mostrarEmojis by remember { mutableStateOf(false) }

    val miId = supabase.auth.currentUserOrNull()?.id ?: ""
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val listaEmojis = listOf(
        "😊", "😂", "🥰", "😍", "😉", "😎", "🤔", "😴", "😭", "😡",
        "👍", "🙌", "❤️", "🔥", "✨", "⭐", "🐾", "🐶", "🐱", "🐶",
        "🏠", "📍", "📞", "🙏", "🎉", "🎁", "🌈", "☀️", "🌙", "🦴"
    )

    LaunchedEffect(conversacion.id) {
        // MARCAR COMO LEÍDO AL ENTRAR
        chatRepository.marcarComoLeido(conversacion.id)

        val otroUsuarioId = if (conversacion.usuario1Id == miId) conversacion.usuario2Id else conversacion.usuario1Id
        val datosOtro = chatRepository.obtenerUsuarioPorId(otroUsuarioId)

        nombreOtroUsuario = datosOtro?.get("nombre") as? String ?: "Usuario"
        avatarOtroUsuario = datosOtro?.get("avatar_url") as? String

        while (true) {
            val nuevosMensajes = chatRepository.obtenerMensajes(conversacion.id)
            if (nuevosMensajes.size != mensajes.size) {
                mensajes = nuevosMensajes
                if (mensajes.isNotEmpty()) {
                    coroutineScope.launch { listState.animateScrollToItem(mensajes.size - 1) }
                }
            }
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                        // Navegar al perfil del otro usuario
                        val otroUsuarioId = if (conversacion.usuario1Id == miId) conversacion.usuario2Id else conversacion.usuario1Id
                        onVerPerfil(otroUsuarioId)
                    }) {
                        if (!avatarOtroUsuario.isNullOrEmpty()) {
                            AsyncImage(
                                model = avatarOtroUsuario,
                                contentDescription = "Foto de perfil",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Text(nombreOtroUsuario, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.Default.ArrowBack, null) }
                },
                windowInsets = WindowInsets.statusBars,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                AnimatedVisibility(visible = mostrarEmojis) {
                    Box(modifier = Modifier.fillMaxWidth().height(250.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(listaEmojis.size) { index ->
                                Text(
                                    text = listaEmojis[index],
                                    fontSize = 32.sp,
                                    modifier = Modifier.clickable { textoMensaje += listaEmojis[index] },
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { mostrarEmojis = !mostrarEmojis },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.EmojiEmotions,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                            tint = if (mostrarEmojis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = textoMensaje,
                        onValueChange = { textoMensaje = it; if(it.isNotEmpty()) mostrarEmojis = false },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Mensaje...") },
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    FloatingActionButton(
                        onClick = {
                            if (textoMensaje.isNotBlank() && !enviando) {
                                val msg = textoMensaje.trim()
                                textoMensaje = ""
                                enviando = true
                                coroutineScope.launch {
                                    chatRepository.enviarMensaje(conversacion.id, msg)
                                    enviando = false
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(mensajes) { mensaje ->
                val esMio = mensaje.remitenteId == miId

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (esMio) Alignment.CenterEnd else Alignment.CenterStart) {
                    Surface(
                        color = if (esMio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp,
                            bottomStart = if (esMio) 16.dp else 4.dp,
                            bottomEnd = if (esMio) 4.dp else 16.dp
                        ),
                        tonalElevation = 1.dp,
                        modifier = Modifier.widthIn(min = 80.dp, max = 300.dp)
                    ) {
                        Box(modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 6.dp)) {
                            val textoConEspacio = mensaje.contenido + "\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0"

                            // ¡AQUÍ ESTÁ EL TAMAÑO AUMENTADO! (22.sp)
                            Text(
                                text = textoConEspacio,
                                color = if (esMio) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp, // Aumentado en un ~50% (antes 15)
                                lineHeight = 25.sp // Espaciado adaptado al nuevo tamaño
                            )

                            Text(
                                text = extraerHora(mensaje.creadoEn ?: ""),
                                fontSize = 11.sp,
                                color = if (esMio) Color.White.copy(alpha = 0.7f) else Color.Gray,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun extraerHora(fechaIso: String): String {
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