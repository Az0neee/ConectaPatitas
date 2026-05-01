package com.example.conectapatitas.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.ui.components.TarjetaMascota
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import kotlinx.coroutines.launch

@Composable
fun PantallaDescubrimiento(alSeleccionarMascota: (Mascota) -> Unit = {}) {
    val mascotaRepository = remember { SupabaseMascotaRepository() }
    var listaMascotas by remember { mutableStateOf<List<Mascota>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Memoria local del celular para recordar a qué le dimos like
    val sharedPreferences = remember { context.getSharedPreferences("MisLikes", Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        listaMascotas = mascotaRepository.obtenerTodasLasMascotas()
        cargando = false
    }

    if (cargando) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (listaMascotas.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay mascotas publicadas aún. ¡Sé el primero!", color = Color.Gray)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listaMascotas) { mascota ->

                // Revisamos si el ID de esta mascota ya está guardado en el celular
                val yaLeDioLike = sharedPreferences.getBoolean(mascota.id, false)

                TarjetaMascota(
                    mascota = mascota,
                    isLiked = yaLeDioLike, // Le decimos a la tarjeta si debe pintar el corazón
                    alHacerClic = { alSeleccionarMascota(mascota) },
                    onLike = {
                        if (!yaLeDioLike) {
                            // 1. Guardamos en el celular que ya le dio like para evitar duplicados
                            sharedPreferences.edit().putBoolean(mascota.id, true).apply()

                            // 2. Sumamos 1 visualmente en la lista al instante
                            listaMascotas = listaMascotas.map {
                                if (it.id == mascota.id) it.copy(likes = (it.likes ?: 0) + 1) else it
                            }

                            // 3. Enviamos el like a Supabase en segundo plano
                            coroutineScope.launch {
                                mascotaRepository.darLike(mascota.id)
                            }
                        }
                    },
                    onShare = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "¡Mira a ${mascota.nombre}! Es un ${mascota.especie} en adopción en ${mascota.ciudad}. ¡Descarga Conecta Patitas!")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Compartir mascota")
                        context.startActivity(shareIntent)
                    }
                )
            }
        }
    }
}