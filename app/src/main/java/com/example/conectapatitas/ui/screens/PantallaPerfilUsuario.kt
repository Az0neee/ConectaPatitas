package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.repository.ChatRepository
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
import kotlinx.coroutines.launch

@Composable
fun PantallaPerfilUsuario(
    usuario: Map<String, Any?>,
    onVolver: () -> Unit,
    onIniciarChat: () -> Unit
) {
    val userId = usuario["id"] as? String ?: ""
    val nombre = usuario["nombre"] as? String ?: "Usuario"
    val region = usuario["region"] as? String ?: ""
    val ciudad = usuario["ciudad"] as? String ?: ""
    val biografia = usuario["biografia"] as? String ?: ""
    val avatarUrl = usuario["avatar_url"] as? String ?: ""
    val username = usuario["username"] as? String ?: ""

    var mascotas by remember { mutableStateOf<List<Mascota>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    val repository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            coroutineScope.launch {
                try {
                    val response = repository.obtenerMascotasDeUsuario(userId)
                    mascotas = response
                } catch (e: Exception) { e.printStackTrace() }
                cargando = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Icon(Icons.Default.ArrowBack, null) }
            Text(nombre, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.width(48.dp))
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AsyncImage(
                        model = avatarUrl.ifEmpty { "https://ui-avatars.com/api/?name=${nombre.replace(" ", "+")}&background=random&color=fff&size=256" },
                        contentDescription = null,
                        modifier = Modifier.size(120.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(nombre, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    if (username.isNotEmpty()) {
                        Text("@$username", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                    }
                    if (region.isNotEmpty() || ciudad.isNotEmpty()) {
                        Text("📍 $ciudad, $region", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                    if (biografia.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(biografia, modifier = Modifier.padding(horizontal = 32.dp), textAlign = TextAlign.Center, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onIniciarChat, modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp).height(48.dp)) {
                        Icon(Icons.Default.Email, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar mensaje", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Text("Publicaciones", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(16.dp))
                }

                if (cargando) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (mascotas.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Este usuario no ha publicado mascotas aún.", color = androidx.compose.ui.graphics.Color.Gray)
                    }
                }
            }

            if (mascotas.isNotEmpty()) {
                item {
                    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        items(mascotas.size) { index ->
                            val mascota = mascotas[index]
                            AsyncImage(
                                model = mascota.fotosUrl.firstOrNull() ?: "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg",
                                contentDescription = null,
                                modifier = Modifier.aspectRatio(1f).padding(1.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}

// Función auxiliar para obtener mascotas de un usuario
suspend fun SupabaseAuthRepository.obtenerMascotasDeUsuario(userId: String): List<Mascota> {
    return try {
        val repository = com.example.conectapatitas.data.repository.SupabaseMascotaRepository()
        val todas = repository.obtenerTodasLasMascotas()
        todas.filter { it.idPublicador == userId }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}
