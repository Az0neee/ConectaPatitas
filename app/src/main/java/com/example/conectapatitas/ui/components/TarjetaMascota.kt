package com.example.conectapatitas.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota

@Composable
fun TarjetaMascota(mascota: Mascota, alHacerClic: () -> Unit) {
    // Variable para controlar si el menú de los 3 puntitos está abierto
    var menuExpandido by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .clickable { alHacerClic() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column {
            // 1. ESPACIO PARA LA FOTO + BOTÓN DE OPCIONES
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = mascota.fotosUrl.firstOrNull() ?: "https://loremflickr.com/600/400/dog,cat",
                    contentDescription = "Foto de ${mascota.nombre}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentScale = ContentScale.Crop
                )

                // Los 3 puntitos arriba a la derecha
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    IconButton(
                        onClick = { menuExpandido = true },
                        // Le ponemos un fondo semitransparente oscuro para que se vea bien en fotos claras
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), shape = CircleShape).size(36.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = Color.White)
                    }

                    // El Menú que se abre al tocar los puntitos
                    DropdownMenu(
                        expanded = menuExpandido,
                        onDismissRequest = { menuExpandido = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reportar publicación", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpandido = false
                                /* Aquí irá la lógica para enviar el reporte a la base de datos */
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Report, contentDescription = "Reportar", tint = MaterialTheme.colorScheme.error)
                            }
                        )
                    }
                }
            }

            // 2. BARRA DE ACCIONES (Like, Chat, Compartir)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { /* Lógica para sumar like */ }) {
                    Icon(Icons.Default.FavoriteBorder, contentDescription = "Me gusta")
                }
                Text(
                    text = "${mascota.likes}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = { /* Abrir Chat */ }) {
                    Icon(Icons.Default.Email, contentDescription = "Mensaje")
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = { /* Acción de Compartir */ }) {
                    Icon(Icons.Default.Share, contentDescription = "Compartir")
                }
            }

            // 3. TEXTOS Y DESCRIPCIÓN
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                Text(
                    text = "${mascota.nombre} • ${mascota.raza}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "📍 ${mascota.ciudad}, ${mascota.region}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = mascota.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3
                )
            }
        }
    }
}