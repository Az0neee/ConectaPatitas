package com.example.conectapatitas.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.repository.ChatRepository
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleMascota(
    mascota: Mascota,
    onVolver: () -> Unit,
    onContactar: (Conversacion) -> Unit
) {
    val chatRepository = remember { ChatRepository() }
    val mascotaRepository = remember { SupabaseMascotaRepository() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Leemos la memoria del celular para saber si ya le dio like antes
    val sharedPreferences = remember { context.getSharedPreferences("MisLikes", Context.MODE_PRIVATE) }

    var cargandoChat by remember { mutableStateOf(false) }

    var likes by remember { mutableStateOf(mascota.likes ?: 0) }
    // Inicializamos basándonos en la memoria local
    var leDioLike by remember { mutableStateOf(sharedPreferences.getBoolean(mascota.id, false)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Mascota") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // 1. FOTO PRINCIPAL
            AsyncImage(
                model = mascota.fotoUrl ?: "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg",
                contentDescription = "Foto de ${mascota.nombre}",
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentScale = ContentScale.Crop
            )

            // 2. DETALLES + BOTONES SOCIALES
            Column(modifier = Modifier.padding(16.dp)) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${mascota.nombre} • ${mascota.especie}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "📍 ${mascota.ciudad}, ${mascota.region}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // --- BOTÓN DE LIKE CON MEMORIA ---
                    IconButton(onClick = {
                        if (!leDioLike) {
                            leDioLike = true
                            likes += 1

                            // Guardamos en la memoria local para evitar el bug
                            sharedPreferences.edit().putBoolean(mascota.id, true).apply()

                            coroutineScope.launch {
                                mascotaRepository.darLike(mascota.id)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (leDioLike) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Me gusta",
                            tint = if (leDioLike) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text("$likes", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))

                    // --- BOTÓN DE COMPARTIR ---
                    IconButton(onClick = {
                        val sendIntent: Intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "¡Mira a ${mascota.nombre}! Es un ${mascota.especie} en adopción en ${mascota.ciudad}. ¡Descarga Conecta Patitas para darle un hogar!"
                            )
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Compartir mascota")
                        context.startActivity(shareIntent)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Sobre mí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = mascota.descripcion, style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                // 3. SECCIÓN DEL PUBLICADOR Y CONTACTO
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(45.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(text = "Publicado por:", style = MaterialTheme.typography.labelSmall)
                        Text(text = "Usuario", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // BOTÓN DE CONTACTAR
                    Button(
                        onClick = {
                            val miId = supabase.auth.currentUserOrNull()?.id
                            if (miId != null && miId != mascota.idPublicador) {
                                cargandoChat = true
                                coroutineScope.launch {
                                    val chatId = chatRepository.obtenerOCrearConversacion(
                                        mascotaId = mascota.id,
                                        usuario1Id = miId,
                                        usuario2Id = mascota.idPublicador
                                    )

                                    if (chatId.isNotEmpty()) {
                                        onContactar(
                                            Conversacion(
                                                id = chatId,
                                                mascotaId = mascota.id,
                                                usuario1Id = miId,
                                                usuario2Id = mascota.idPublicador
                                            )
                                        )
                                    }
                                    cargandoChat = false
                                }
                            }
                        },
                        enabled = !cargandoChat
                    ) {
                        if (cargandoChat) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Contactar")
                        }
                    }
                }
            }
        }
    }
}