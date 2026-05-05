package com.example.conectapatitas.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Conversacion
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.repository.ChatRepository
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
// IMPORTACIONES PARA EL ANTI-SPAM
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleMascota(
    mascota: Mascota,
    onVolver: () -> Unit,
    onContactar: (Conversacion) -> Unit,
    onEditar: () -> Unit = {}
) {
    val chatRepository = remember { ChatRepository() }
    val mascotaRepository = remember { SupabaseMascotaRepository() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var cargandoChat by remember { mutableStateOf(false) }

    var likes by remember { mutableStateOf(mascota.likes ?: 0) }
    var leDioLike by remember { mutableStateOf(false) }

    // Controlador de trabajos para cancelar clics rápidos
    var jobLike by remember { mutableStateOf<Job?>(null) }

    val escalaCorazon by animateFloatAsState(
        targetValue = if (leDioLike) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "animacion_corazon_detalle"
    )

    LaunchedEffect(mascota.id) {
        leDioLike = mascotaRepository.verificarLike(mascota.id)
        val mascotaReal = mascotaRepository.obtenerMascotaPorId(mascota.id)
        if (mascotaReal != null) {
            likes = mascotaReal.likes ?: 0
        }
    }

    BackHandler(onBack = onVolver)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Detalle de Mascota", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    TextButton(onClick = onEditar) {
                        Text("Editar", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                val listState = rememberLazyListState()

                LazyRow(
                    state = listState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (mascota.fotosUrl.isEmpty()) {
                        item {
                            AsyncImage(
                                model = "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg",
                                contentDescription = "Foto por defecto",
                                modifier = Modifier.fillParentMaxWidth().fillMaxHeight(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        items(mascota.fotosUrl) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = "Foto de ${mascota.nombre}",
                                modifier = Modifier.fillParentMaxWidth().fillMaxHeight(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                val estaDisponible = mascota.estadoAdopcion == "disponible" || mascota.estadoAdopcion == null
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .background(
                            if (estaDisponible) Color(0xFF4CAF50) else Color(0xFFF44336),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (estaDisponible) "En adopción" else "Adoptado",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                if (mascota.fotosUrl.size > 1) {
                    val currentIndex by remember {
                        derivedStateOf { listState.firstVisibleItemIndex + 1 }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$currentIndex / ${mascota.fotosUrl.size}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {

                        IconButton(
                            onClick = {
                                // 1. Cambiamos la pantalla INSTANTÁNEAMENTE
                                val nuevoEstado = !leDioLike
                                leDioLike = nuevoEstado
                                likes = if (nuevoEstado) likes + 1 else maxOf(0, likes - 1)

                                // 2. Si hay una conexión en camino, la CANCELAMOS (Filtro Anti-Spam)
                                jobLike?.cancel()

                                // 3. Creamos una nueva conexión con un retraso silencioso
                                jobLike = coroutineScope.launch {
                                    delay(400) // Esperamos casi medio segundo a que termine de hacer clics

                                    // Enviamos la decisión final a la BD
                                    val totalReal = mascotaRepository.setLike(mascota.id, nuevoEstado)

                                    if (totalReal != null) {
                                        likes = totalReal // Sincroniza la verdad
                                    } else {
                                        // Si falla el internet, deshacemos todo
                                        leDioLike = !nuevoEstado
                                        likes = if (!nuevoEstado) likes + 1 else maxOf(0, likes - 1)
                                    }
                                }
                            }
                        ) {
                            val colorCorazon = if (leDioLike) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

                            Icon(
                                imageVector = if (leDioLike) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Me gusta",
                                tint = colorCorazon,
                                modifier = Modifier.scale(escalaCorazon).size(32.dp)
                            )
                        }
                        Text(text = "$likes", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = mascota.nombre,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${mascota.ciudad}, ${mascota.region}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
                        IconButton(onClick = {
                            val sendIntent: Intent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "¡Mira a ${mascota.nombre}! Es un ${mascota.especie} en adopción en ${mascota.ciudad}. ¡Descarga AdoptaPatitas!")
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Compartir mascota")
                            context.startActivity(shareIntent)
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Compartir", modifier = Modifier.size(28.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SuggestionChip(onClick = { }, label = { Text(mascota.especie.replaceFirstChar { it.uppercase() }) }, icon = { Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(16.dp)) })
                    Spacer(modifier = Modifier.width(8.dp))
                    if (mascota.raza.isNotEmpty()) {
                        SuggestionChip(onClick = { }, label = { Text(mascota.raza) })
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (mascota.edadMeses != null && mascota.edadMeses > 0) {
                        SuggestionChip(onClick = { }, label = { Text("${mascota.edadMeses} meses") }, icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) })
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text(text = "Sobre mí", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = mascota.descripcion, style = MaterialTheme.typography.bodyLarge, lineHeight = 24.sp)
                Spacer(modifier = Modifier.height(32.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp)).padding(16.dp)
                ) {
                    Surface(modifier = Modifier.size(50.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Publicado por", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "Cuidador Responsable", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val miId = supabase.auth.currentUserOrNull()?.id
                        if (miId != null && miId != mascota.idPublicador) {
                            cargandoChat = true
                            coroutineScope.launch {
                                val chatId = chatRepository.obtenerOCrearConversacion(mascotaId = mascota.id, usuario1Id = miId, usuario2Id = mascota.idPublicador)
                                if (chatId.isNotEmpty()) {
                                    onContactar(Conversacion(id = chatId, mascotaId = mascota.id, usuario1Id = miId, usuario2Id = mascota.idPublicador))
                                }
                                cargandoChat = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = !cargandoChat
                ) {
                    if (cargandoChat) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp) else Text("Contactar", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}