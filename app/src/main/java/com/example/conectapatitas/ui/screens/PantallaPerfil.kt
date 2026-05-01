package com.example.conectapatitas.ui.screens

import androidx.activity.compose.BackHandler // IMPORTANTE: Interceptor del botón Atrás
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.conectapatitas.data.repository.SupabaseAuthRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPerfil(onCerrarSesion: () -> Unit) {
    var mostrandoConfiguracion by remember { mutableStateOf(false) }
    var mostrarDialogoSalir by remember { mutableStateOf(false) }
    var mostrarDialogoEditar by remember { mutableStateOf(false) }

    val authRepository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    var nombreUsuario by remember { mutableStateOf("Cargando...") }
    var biografia by remember { mutableStateOf("Amante de los animales 🐶🐱") }
    var ubicacion by remember { mutableStateOf("") }
    var misPublicaciones by remember { mutableStateOf<List<String>>(emptyList()) }

    var nuevaBioTemp by remember { mutableStateOf("") }
    var nuevoNombreTemp by remember { mutableStateOf("") }

    // --- GUARDIÁN DEL BOTÓN ATRÁS PARA EL PERFIL ---
    // Solo se activa si la configuración está abierta
    BackHandler(enabled = mostrandoConfiguracion) {
        if (mostrarDialogoEditar) {
            mostrarDialogoEditar = false // Cierra el cuadro de editar
        } else if (mostrarDialogoSalir) {
            mostrarDialogoSalir = false // Cierra el cuadro de salir
        } else {
            mostrandoConfiguracion = false // Vuelve a la vista normal de perfil
        }
    }

    LaunchedEffect(Unit) {
        val datos = authRepository.obtenerDatosUsuario()
        if (datos != null) {
            nombreUsuario = datos["nombre"] as? String ?: "Usuario"
            biografia = datos["biografia"] as? String ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31"
            val ciudad = datos["ciudad"] as? String ?: ""
            val region = datos["region"] as? String ?: ""
            if (ciudad.isNotEmpty()) ubicacion = "📍 $ciudad, $region"
        } else {
            nombreUsuario = "Usuario"
        }
        misPublicaciones = authRepository.obtenerFotosMisMascotas()
    }

    if (mostrandoConfiguracion) {
        // --- VISTA CONFIGURACIÓN ---
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Configuración", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { mostrandoConfiguracion = false }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                ListItem(
                    headlineContent = { Text("Editar Perfil") },
                    leadingContent = { Icon(Icons.Default.Edit, null) },
                    modifier = Modifier.clickable {
                        nuevaBioTemp = biografia
                        nuevoNombreTemp = nombreUsuario
                        mostrarDialogoEditar = true
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                ListItem(
                    headlineContent = { Text("Cerrar Sesión", color = Color.Red, fontWeight = FontWeight.Bold) },
                    leadingContent = { Icon(Icons.Default.ExitToApp, null, tint = Color.Red) },
                    modifier = Modifier.clickable { mostrarDialogoSalir = true }
                )
            }
        }

        if (mostrarDialogoEditar) {
            AlertDialog(
                onDismissRequest = { mostrarDialogoEditar = false },
                title = { Text("Editar Perfil") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = nuevoNombreTemp, onValueChange = { nuevoNombreTemp = it }, label = { Text("Nombre") })
                        OutlinedTextField(value = nuevaBioTemp, onValueChange = { nuevaBioTemp = it }, label = { Text("Biografía") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        coroutineScope.launch {
                            val exitoBio = authRepository.actualizarBiografia(nuevaBioTemp)
                            val exitoNombre = authRepository.actualizarNombre(nuevoNombreTemp)
                            if (exitoBio && exitoNombre) {
                                biografia = nuevaBioTemp
                                nombreUsuario = nuevoNombreTemp
                            }
                            mostrarDialogoEditar = false
                        }
                    }) { Text("Guardar") }
                }
            )
        }

        if (mostrarDialogoSalir) {
            AlertDialog(
                onDismissRequest = { mostrarDialogoSalir = false },
                title = { Text("Cerrar Sesión") },
                text = { Text("¿Seguro que quieres salir?") },
                confirmButton = {
                    TextButton(onClick = {
                        coroutineScope.launch {
                            authRepository.cerrarSesion()
                            onCerrarSesion()
                        }
                    }) { Text("Sí, salir", color = Color.Red) }
                },
                dismissButton = { TextButton(onClick = { mostrarDialogoSalir = false }) { Text("Cancelar") } }
            )
        }
    }
    else {
        // --- VISTA PERFIL (CON TOP APP BAR) ---
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = nombreUsuario, fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { mostrandoConfiguracion = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Configuración")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // 1. FOTO + STATS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(45.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${misPublicaciones.size}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Publicados", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("0", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Adoptados", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // 2. BIO Y UBICACIÓN
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                    if (ubicacion.isNotEmpty()) {
                        Text(text = ubicacion, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(text = biografia, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp)

                // 3. GRILLA DE FOTOS REALES
                if (misPublicaciones.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Aún no has publicado mascotas.", color = Color.Gray)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(1.dp)
                    ) {
                        items(misPublicaciones) { urlFoto ->
                            AsyncImage(
                                model = urlFoto,
                                contentDescription = "Publicación propia",
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(1.dp)
                                    .background(Color.LightGray),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}