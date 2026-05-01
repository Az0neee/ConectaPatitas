package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleMascota(mascota: Mascota, onVolver: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(mascota.nombre) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()) // Para poder hacer scroll si el texto es largo
        ) {
            // 1. FOTO PRINCIPAL Y CARRUSEL
            AsyncImage(
                model = mascota.fotosUrl.firstOrNull() ?: "https://demofree.sirv.com/nope-not-here.jpg", // Foto principal o un error
                contentDescription = "Foto de ${mascota.nombre}",
                modifier = Modifier.fillMaxWidth().height(300.dp),
                contentScale = ContentScale.Crop // Recorta la foto para que llene el espacio bonito
            )

            // Si hay más de una foto, mostramos un carrusel deslizable hacia el lado
            if (mascota.fotosUrl.size > 1) {
                LazyRow(modifier = Modifier.padding(8.dp)) {
                    items(mascota.fotosUrl) { urlFoto ->
                        AsyncImage(
                            model = urlFoto,
                            contentDescription = "Más fotos",
                            modifier = Modifier.size(100.dp).padding(4.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            // 2. DETALLES DE LA MASCOTA
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "${mascota.nombre} • ${mascota.raza}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(text = "📍 ${mascota.ciudad}, ${mascota.region}", color = MaterialTheme.colorScheme.primary)

                Spacer(modifier = Modifier.height(16.dp))

                Text(text = "Sobre mí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = mascota.descripcion, style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(24.dp))
                Divider() // Una línea separadora
                Spacer(modifier = Modifier.height(16.dp))

                // 3. QUIÉN LO PUBLICÓ
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = "Publicador", modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = "Publicado por:", style = MaterialTheme.typography.bodySmall)
                        // Aquí luego pondremos el nombre real del usuario de la base de datos
                        Text(text = "Usuario #${mascota.idPublicador}", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(onClick = { /* Iniciar chat */ }) {
                        Text("Contactar")
                    }
                }
            }
        }
    }
}