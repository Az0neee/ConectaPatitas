package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.RadioButton
import android.widget.Toast
import androidx.compose.foundation.clickable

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
    var mostrarMenuOpciones by remember { mutableStateOf(false) }
    var mostrarDialogoDenuncia by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val razonesDenuncia: List<String> = listOf("Contenido inapropiado", "Acoso", "Fraude o estafa", "Spam", "Otro")
    var selectedRazonIndex by remember { mutableStateOf(0) }
    var detallesDenuncia by remember { mutableStateOf("") }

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
            Box {
                IconButton(onClick = { mostrarMenuOpciones = true }) { Icon(Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onSurface) }
                DropdownMenu(expanded = mostrarMenuOpciones, onDismissRequest = { mostrarMenuOpciones = false }) {
                    DropdownMenuItem(text = { Text("Denunciar usuario", color = MaterialTheme.colorScheme.error) }, onClick = { mostrarMenuOpciones = false; mostrarDialogoDenuncia = true })
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    if (username.isNotEmpty()) {
                        Text(username, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    AsyncImage(
                        model = avatarUrl.ifEmpty { "https://ui-avatars.com/api/?name=${nombre.replace(" ", "+")}&background=random&color=fff&size=256" },
                        contentDescription = null,
                        modifier = Modifier.size(120.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(nombre, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    val ubicacion = listOfNotNull(ciudad.takeIf { it.isNotEmpty() }, region.takeIf { it.isNotEmpty() }).joinToString(", ")
                    if (ubicacion.isNotEmpty()) {
                        Text("📍 $ubicacion", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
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
                    Text("Publicaciones", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), textAlign = TextAlign.Start)
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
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

    if (mostrarDialogoDenuncia) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoDenuncia = false },
            title = { Text("Denunciar usuario", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text("Selecciona el motivo de la denuncia:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    razonesDenuncia.forEachIndexed { index, razon ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { selectedRazonIndex = index }.padding(vertical = 4.dp)
                        ) {
                            RadioButton(selected = selectedRazonIndex == index, onClick = { selectedRazonIndex = index })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(razon, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (selectedRazonIndex == razonesDenuncia.size - 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = detallesDenuncia,
                            onValueChange = { detallesDenuncia = it },
                            label = { Text("Detalles adicionales (opcional)") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            try {
                                val miId = supabase.auth.currentUserOrNull()?.id
                                if (miId != null && userId.isNotEmpty()) {
                                    val chatRepo = ChatRepository()
                                    val razonTexto = if (selectedRazonIndex < razonesDenuncia.size) razonesDenuncia[selectedRazonIndex] as String else ""
                                    val exito = chatRepo.enviarDenuncia(miId, userId, razonTexto, detallesDenuncia)
                                    if (exito) {
                                        Toast.makeText(context, "Denuncia enviada exitosamente", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Error al enviar denuncia", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) { e.printStackTrace() }
                        }
                        mostrarDialogoDenuncia = false
                        selectedRazonIndex = 0
                        detallesDenuncia = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Enviar denuncia", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarDialogoDenuncia = false
                    selectedRazonIndex = 0
                    detallesDenuncia = ""
                }) { Text("Cancelar") }
            }
        )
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
