package com.example.conectapatitas.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.ui.components.TarjetaMascota
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private var cacheMascotas: List<Mascota>? = null
private var cacheLikes: Map<String, Boolean>? = null

@Composable
fun PantallaDescubrimiento(alSeleccionarMascota: (Mascota) -> Unit = {}) {
    val mascotaRepository = remember { SupabaseMascotaRepository() }

    var listaMascotas by remember { mutableStateOf<List<Mascota>>(cacheMascotas ?: emptyList()) }
    var misLikes by remember { mutableStateOf<Map<String, Boolean>>(cacheLikes ?: emptyMap()) }
    var cargando by remember { mutableStateOf(cacheMascotas == null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val likeJobs = remember { mutableMapOf<String, Job>() }
    val listState = rememberLazyListState()

    // --- VARIABLES DEL PULL-TO-REFRESH PROFESIONAL ---
    var pullDesplazamiento by remember { mutableStateOf(0f) }
    val limiteRecarga = 150f // Distancia necesaria para activar la recarga

    val descargarDatos = {
        cargando = true
        coroutineScope.launch {
            val mascotas = mascotaRepository.obtenerTodasLasMascotas()

            val likesResult = mascotas.map { mascota ->
                async { mascota.id to mascotaRepository.verificarLike(mascota.id) }
            }.awaitAll().toMap()

            listaMascotas = mascotas
            misLikes = likesResult

            cacheMascotas = mascotas
            cacheLikes = likesResult

            cargando = false
            pullDesplazamiento = 0f // Al terminar, ordenamos que el indicador vuelva a subir
        }
    }

    LaunchedEffect(Unit) {
        if (cacheMascotas == null) descargarDatos()
    }

    // --- MOTOR TÁCTIL BLINDADO CON "EFECTO LIGA" ---
    val conexionScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullDesplazamiento > 0f && available.y < 0f) {
                    val nuevoDesplazamiento = pullDesplazamiento + (available.y * 0.5f)
                    pullDesplazamiento = maxOf(0f, nuevoDesplazamiento)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val estamosEnElTopeExacto = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0

                if (estamosEnElTopeExacto && available.y > 0f && !cargando) {
                    // Multiplicamos por 0.5f para crear "resistencia" táctil (se siente pesado y fluido)
                    pullDesplazamiento += available.y * 0.5f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDesplazamiento > limiteRecarga && !cargando) {
                    descargarDatos()
                } else {
                    pullDesplazamiento = 0f
                }
                return Velocity.Zero
            }
        }
    }

    // --- CÁLCULO MATEMÁTICO: POSICIÓN DEL CÍRCULO ---
    val mostrarBolita = cargando && listaMascotas.isNotEmpty()
    val offsetYDestinoIndicador = when {
        mostrarBolita -> 16.dp
        pullDesplazamiento > 0f -> {
            val progreso = minOf(1f, pullDesplazamiento / limiteRecarga)
            (-60 + (progreso * 76)).dp
        }
        else -> (-60).dp
    }

    // --- CÁLCULO MATEMÁTICO: DESPLAZAMIENTO FÍSICO DE LOS CUADROS ---
    val offsetYDestinoLista = when {
        mostrarBolita -> 0.dp // Rebota suavemente a su lugar mientras carga
        pullDesplazamiento > 0f -> {
            val progreso = minOf(1f, pullDesplazamiento / limiteRecarga)
            (progreso * 60).dp // Empuja la lista hacia abajo hasta 60dp
        }
        else -> 0.dp
    }

    // Animación suave de rebote para el círculo
    val offsetYAnimadoIndicador by animateDpAsState(
        targetValue = offsetYDestinoIndicador,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "animacion_recarga"
    )

    // Animación de resorte para los cuadros de mascotas
    val desplazamientoListaAnimado by animateDpAsState(
        targetValue = offsetYDestinoLista,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "animacion_lista"
    )

    val fondoGradiente = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fondoGradiente)
            .nestedScroll(conexionScroll)
    ) {
        if (cargando && listaMascotas.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Buscando peluditos...", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium, fontSize = 16.sp)
            }
        } else if (listaMascotas.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = desplazamientoListaAnimado) // La pantalla vacía también baja al arrastrar
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(100.dp))
                Icon(Icons.Default.Pets, contentDescription = "Sin mascotas", modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Aún no hay peluditos", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("¡Sé el primero en publicar una mascota para adopción!\n\n(Desliza hacia abajo para actualizar)", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = desplazamientoListaAnimado), // MAGIA: Aquí desplazamos físicamente los cuadros
                contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
            ) {
                items(listaMascotas) { mascota ->
                    val estaLikeada = misLikes[mascota.id] ?: false
                    val likesActuales = mascota.likes ?: 0

                    TarjetaMascota(
                        mascota = mascota,
                        isLiked = estaLikeada,
                        alHacerClic = { alSeleccionarMascota(mascota) },
                        onLike = {
                            val nuevoEstado = !estaLikeada
                            val nuevosLikes = if (nuevoEstado) likesActuales + 1 else maxOf(0, likesActuales - 1)

                            misLikes = misLikes.toMutableMap().apply { put(mascota.id, nuevoEstado) }
                            listaMascotas = listaMascotas.map {
                                if (it.id == mascota.id) it.copy(likes = nuevosLikes) else it
                            }

                            likeJobs[mascota.id]?.cancel()

                            likeJobs[mascota.id] = coroutineScope.launch {
                                delay(400)
                                val totalReal = mascotaRepository.setLike(mascota.id, nuevoEstado)

                                if (totalReal != null) {
                                    listaMascotas = listaMascotas.map {
                                        if (it.id == mascota.id) it.copy(likes = totalReal) else it
                                    }
                                } else {
                                    misLikes = misLikes.toMutableMap().apply { put(mascota.id, estaLikeada) }
                                    listaMascotas = listaMascotas.map {
                                        if (it.id == mascota.id) it.copy(likes = likesActuales) else it
                                    }
                                }
                            }
                        },
                        onShare = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "¡Mira a ${mascota.nombre}! Es un ${mascota.especie} en adopción en ${mascota.ciudad}. ¡Descarga AdoptaPatitas!")
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Compartir mascota")
                            context.startActivity(shareIntent)
                        }
                    )
                }
            }
        }

        // --- INDICADOR FLOTANTE ---
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = offsetYAnimadoIndicador)
                .size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (cargando && listaMascotas.isNotEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    // MAGIA: Dividimos la rotación entre 2.5f para que gire despacio y elegante
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualizar",
                        modifier = Modifier.size(24.dp).rotate(pullDesplazamiento / 2.5f),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}