package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.ui.components.TarjetaMascota
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository // Importación actualizada

@Composable
fun PantallaDescubrimiento(alSeleccionarMascota: (Mascota) -> Unit = {}) {
    // Cambiado al nuevo repositorio
    val mascotaRepository = remember { SupabaseMascotaRepository() }

    // Aquí guardaremos las mascotas reales que lleguen de internet
    var listaMascotas by remember { mutableStateOf<List<Mascota>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    // Esto se ejecuta automáticamente al abrir la pestaña Inicio
    LaunchedEffect(Unit) {
        listaMascotas = mascotaRepository.obtenerTodasLasMascotas()
        cargando = false
    }

    if (cargando) {
        // Muestra una ruedita de carga mientras descarga los datos
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (listaMascotas.isEmpty()) {
        // Si la base de datos está vacía
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay mascotas publicadas aún. ¡Sé el primero!", color = Color.Gray)
        }
    } else {
        // Muestra la lista real
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listaMascotas) { mascota ->
                TarjetaMascota(
                    mascota = mascota,
                    alHacerClic = { alSeleccionarMascota(mascota) }
                )
            }
        }
    }
}