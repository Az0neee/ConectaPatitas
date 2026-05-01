package com.example.conectapatitas.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler // IMPORTANTE: Para interceptar el botón Atrás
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
import kotlinx.coroutines.delay // IMPORTANTE: Para el temporizador de 2 segundos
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

    // Estado para controlar el doble toque para salir
    var presionoAtrasUnaVez by remember { mutableStateOf(false) }

    // --- EL GUARDIÁN DEL BOTÓN ATRÁS ---
    BackHandler {
        if (mostrandoFormulario) {
            mostrandoFormulario = false // Cierra el formulario
        } else if (chatAbierto != null) {
            chatAbierto = null // Cierra el chat
        } else if (mascotaSeleccionada != null) {
            mascotaSeleccionada = null // Cierra el detalle de la mascota
        } else if (pestañaActual != "inicio") {
            pestañaActual = "inicio" // Vuelve a la pestaña de inicio si estás en otra
        } else {
            // Si está en el inicio y no hay nada abierto: Doble toque para salir
            if (presionoAtrasUnaVez) {
                (context as? android.app.Activity)?.finish() // Cierra la app de verdad
            } else {
                presionoAtrasUnaVez = true
                Toast.makeText(context, "Presiona de nuevo para salir", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Temporizador: Si pasan 2 segundos, reiniciamos el contador del doble toque
    LaunchedEffect(presionoAtrasUnaVez) {
        if (presionoAtrasUnaVez) {
            delay(2000L)
            presionoAtrasUnaVez = false
        }
    }
    // --- FIN DEL GUARDIÁN ---

    if (mostrandoFormulario) {
        PantallaPublicar(
            onCancelar = { mostrandoFormulario = false },
            onPublicar = { nom, esp, raz, reg, ciu, desc, foto ->
                coroutineScope.launch {
                    val exito = mascotaRepository.publicarMascota(
                        context = context,
                        nombre = nom,
                        especie = esp,
                        raza = raz,
                        region = reg,
                        ciudad = ciu,
                        descripcion = desc,
                        fotoUri = foto
                    )
                    if (exito) {
                        mostrandoFormulario = false
                        pestañaActual = "inicio"
                    } else {
                        Toast.makeText(context, "Error al subir. Revisa tu conexión o permisos.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
    else if (chatAbierto != null) {
        PantallaChatIndividual(
            chatId = chatAbierto!!.id,
            mascotaId = chatAbierto!!.mascotaId ?: "",
            onVolver = { chatAbierto = null }
        )
    }
    else if (mascotaSeleccionada != null) {
        PantallaDetalleMascota(
            mascota = mascotaSeleccionada!!,
            onVolver = { mascotaSeleccionada = null },
            onContactar = { conversacion ->
                chatAbierto = conversacion
            }
        )
    }
    else {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "Conecta Patitas",
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Cursive,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp
                        )
                    },
                    windowInsets = WindowInsets.statusBars,
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            floatingActionButton = {
                if (pestañaActual != "perfil") {
                    FloatingActionButton(
                        onClick = { mostrandoFormulario = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Dar en Adopción")
                    }
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio") },
                        selected = pestañaActual == "inicio",
                        onClick = { pestañaActual = "inicio" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                        label = { Text("Buscar") },
                        selected = pestañaActual == "buscar",
                        onClick = { pestañaActual = "buscar" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.ChatBubble, contentDescription = "Chats") },
                        label = { Text("Chats") },
                        selected = pestañaActual == "chats",
                        onClick = { pestañaActual = "chats" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") },
                        label = { Text("Perfil") },
                        selected = pestañaActual == "perfil",
                        onClick = { pestañaActual = "perfil" }
                    )
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                when (pestañaActual) {
                    "inicio" -> {
                        PantallaDescubrimiento(alSeleccionarMascota = { mascota ->
                            mascotaSeleccionada = mascota
                        })
                    }
                    "buscar" -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Buscador por Raza y Ciudad")
                        }
                    }
                    "chats" -> {
                        PantallaListaChats(alSeleccionarChat = { conversacion ->
                            chatAbierto = conversacion
                        })
                    }
                    "perfil" -> {
                        PantallaPerfil(onCerrarSesion = onCerrarSesion)
                    }
                }
            }
        }
    }
}