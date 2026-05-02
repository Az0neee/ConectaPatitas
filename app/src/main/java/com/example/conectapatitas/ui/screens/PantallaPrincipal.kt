package com.example.conectapatitas.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(onCerrarSesion: () -> Unit = {}) {
    var pestañaActual by remember { mutableStateOf("inicio") }
    var mascotaSeleccionada by remember { mutableStateOf<Mascota?>(null) }
    var mostrandoFormulario by remember { mutableStateOf(false) }
    var chatAbierto by remember { mutableStateOf<Conversacion?>(null) }

    val mascotaRepository = remember { SupabaseMascotaRepository() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var presionoAtrasUnaVez by remember { mutableStateOf(false) }

    BackHandler {
        if (mostrandoFormulario) {
            mostrandoFormulario = false
        } else if (chatAbierto != null) {
            chatAbierto = null
        } else if (mascotaSeleccionada != null) {
            mascotaSeleccionada = null
        } else if (pestañaActual != "inicio") {
            pestañaActual = "inicio"
        } else {
            if (presionoAtrasUnaVez) {
                (context as? android.app.Activity)?.finish()
            } else {
                presionoAtrasUnaVez = true
                Toast.makeText(context, "Presiona de nuevo para salir", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(presionoAtrasUnaVez) {
        if (presionoAtrasUnaVez) {
            delay(2000L)
            presionoAtrasUnaVez = false
        }
    }

    if (mostrandoFormulario) {
        PantallaPublicar(
            onCancelar = { mostrandoFormulario = false },
            // AHORA RECIBIMOS LA EDAD (Int?) Y LA LISTA DE FOTOS (List<Uri>)
            onPublicar = { nom, esp, raz, edad, reg, ciu, desc, fotos ->
                coroutineScope.launch {
                    val exito = mascotaRepository.publicarMascota(
                        context = context,
                        nombre = nom,
                        especie = esp,
                        raza = raz,
                        edadMeses = edad, // Pasamos la edad
                        region = reg,
                        ciudad = ciu,
                        descripcion = desc,
                        fotosUris = fotos // Pasamos la lista de imágenes
                    )
                    if (exito) {
                        mostrandoFormulario = false
                        pestañaActual = "inicio"
                    } else {
                        Toast.makeText(context, "Error al subir. Revisa tu conexión.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
    else if (chatAbierto != null) {
        PantallaChatIndividual(chatId = chatAbierto!!.id, mascotaId = chatAbierto!!.mascotaId ?: "", onVolver = { chatAbierto = null })
    }
    else if (mascotaSeleccionada != null) {
        PantallaDetalleMascota(mascota = mascotaSeleccionada!!, onVolver = { mascotaSeleccionada = null }, onContactar = { chatAbierto = it })
    }
    else {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text("Conecta Patitas", color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold, fontSize = 32.sp)
                    },
                    windowInsets = WindowInsets.statusBars,
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            floatingActionButton = {
                if (pestañaActual != "perfil") {
                    FloatingActionButton(onClick = { mostrandoFormulario = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Icon(Icons.Default.Add, contentDescription = "Dar en Adopción")
                    }
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(icon = { Icon(Icons.Default.Home, "Inicio") }, label = { Text("Inicio") }, selected = pestañaActual == "inicio", onClick = { pestañaActual = "inicio" })
                    NavigationBarItem(icon = { Icon(Icons.Default.Search, "Buscar") }, label = { Text("Buscar") }, selected = pestañaActual == "buscar", onClick = { pestañaActual = "buscar" })
                    NavigationBarItem(icon = { Icon(Icons.Default.ChatBubble, "Chats") }, label = { Text("Chats") }, selected = pestañaActual == "chats", onClick = { pestañaActual = "chats" })
                    NavigationBarItem(icon = { Icon(Icons.Default.Person, "Perfil") }, label = { Text("Perfil") }, selected = pestañaActual == "perfil", onClick = { pestañaActual = "perfil" })
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                when (pestañaActual) {
                    "inicio" -> PantallaDescubrimiento(alSeleccionarMascota = { mascotaSeleccionada = it })
                    "buscar" -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Buscador por Raza y Ciudad") }
                    "chats" -> PantallaListaChats(alSeleccionarChat = { chatAbierto = it })
                    "perfil" -> PantallaPerfil(onCerrarSesion = onCerrarSesion)
                }
            }
        }
    }
}