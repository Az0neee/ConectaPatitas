package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.repository.ChatRepository
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleMascota(
    mascota: Mascota,
    onVolver: () -> Unit,
    onContactar: (Conversacion) -> Unit // Agregamos el parámetro que pedía PantallaPrincipal
) {
    val chatRepository = remember { ChatRepository() }
    val coroutineScope = rememberCoroutineScope()
    var cargandoChat by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(mascota.nombre) },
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
            // Cambiado 'fotosUrl.firstOrNull()' por 'fotoUrl' que es el nuevo modelo
            AsyncImage(
                model = mascota.fotoUrl ?: "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg",
                contentDescription = "Foto de ${mascota.nombre}",
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentScale = ContentScale.Crop
            )

            // 2. DETALLES DE LA MASCOTA
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "${mascota.nombre} • ${mascota.especie}", // Cambiado raza por especie
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "📍 ${mascota.ciudad}, ${mascota.region}",
                    color = MaterialTheme.colorScheme.primary
                )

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
                        shape = androidx.compose.foundation.shape.CircleShape,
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

                    // BOTÓN DE CONTACTAR CON LÓGICA DE SUPABASE
                    Button(
                        onClick = {
                            val miId = supabase.auth.currentUserOrNull()?.id
                            if (miId != null && miId != mascota.idPublicador) {
                                cargandoChat = true
                                coroutineScope.launch {
                                    // 1. Buscamos o creamos la conversación
                                    val chatId = chatRepository.obtenerOCrearConversacion(
                                        mascotaId = mascota.id,
                                        usuario1Id = miId,
                                        usuario2Id = mascota.idPublicador
                                    )

                                    // 2. Si tenemos el ID, notificamos a la PantallaPrincipal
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