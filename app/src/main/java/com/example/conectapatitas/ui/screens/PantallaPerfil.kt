package com.example.conectapatitas.ui.screens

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
import com.example.conectapatitas.data.repository.SupabaseAuthRepository // Importación actualizada

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPerfil(onCerrarSesion: () -> Unit) {
    var mostrandoConfiguracion by remember { mutableStateOf(false) }
    var mostrarDialogoSalir by remember { mutableStateOf(false) }
    var mostrarDialogoEditar by remember { mutableStateOf(false) }

    // Cambiado al nuevo repositorio de Supabase
    val authRepository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    var nombreUsuario by remember { mutableStateOf("Cargando...") }
    var biografia by remember { mutableStateOf("Amante de los animales 🐶🐱") }
    var ubicacion by remember { mutableStateOf("") }
    var misPublicaciones by remember { mutableStateOf<List<String>>(emptyList()) }

    var nuevaBioTemp by remember { mutableStateOf("") }
    var nuevoNombreTemp by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // La lectura del diccionario se mantiene igual ya que lo configuramos
        // en SupabaseAuthRepository para devolver un Map<String, Any>
        val datos = authRepository.obtenerDatosUsuario()
        if (datos != null) {
            nombreUsuario = datos["nombre"] as? String ?: "Usuario"
            biografia = datos["biografia"] as? String ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31"
            val ciudad = datos["ciudad"] as? String ?: ""
            val region = datos["region"] as? String ?: ""
            if (ciudad.isNotEmpty()) ubicacion = "📍 $ciudad, $region"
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
                            // Primero actualizamos los datos en la base de datos
                            val exitoBio = authRepository.actualizarBiografia(nuevaBioTemp)
                            val exitoNombre = authRepository.actualizarNombre(nuevoNombreTemp)

                            // Si se actualizaron correctamente, actualizamos la UI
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
                            // Hacemos el signOut de forma asíncrona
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
        // --- VISTA PERFIL (COMPACTA Y ALTA) ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. TUERCA (Más arriba posible)
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { mostrandoConfiguracion = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Configuración", modifier = Modifier.size(24.dp))
                }
            }

            // 2. FOTO + STATS (Instagram Style)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(75.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${misPublicaciones.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Publicados", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("0", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Adoptados", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // 3. NOMBRE Y BIO (Alineado izquierda)
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(text = nombreUsuario, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (ubicacion.isNotEmpty()) {
                    Text(text = ubicacion, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = biografia, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp)

            // 4. GRILLA DE FOTOS REALES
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