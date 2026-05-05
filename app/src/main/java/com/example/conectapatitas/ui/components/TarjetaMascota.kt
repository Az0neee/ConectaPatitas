package com.example.conectapatitas.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota

@Composable
fun TarjetaMascota(
    mascota: Mascota,
    isLiked: Boolean,
    alHacerClic: () -> Unit,
    onLike: () -> Unit,
    onShare: () -> Unit
) {
    var menuExpandido by remember { mutableStateOf(false) }

    // --- MAGIA: Animación de rebote para el corazón ---
    val escalaCorazon by animateFloatAsState(
        targetValue = if (isLiked) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "animacion_corazon"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .clickable { alHacerClic() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column {
            // 1. ESPACIO PARA LA FOTO
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = mascota.fotosUrl.firstOrNull() ?: "https://loremflickr.com/600/400/dog,cat",
                    contentDescription = "Foto de ${mascota.nombre}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentScale = ContentScale.Crop
                )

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

                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    IconButton(
                        onClick = { menuExpandido = true },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), shape = CircleShape).size(36.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = menuExpandido,
                        onDismissRequest = { menuExpandido = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reportar publicación", color = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpandido = false },
                            leadingIcon = {
                                Icon(Icons.Default.Report, contentDescription = "Reportar", tint = MaterialTheme.colorScheme.error)
                            }
                        )
                    }
                }
            }

            // 2. BARRA DE ACCIONES
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Me gusta",
                        tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.scale(escalaCorazon) // Aplicamos la animación aquí
                    )
                }
                Text(
                    text = "${mascota.likes ?: 0}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = { /* Lógica de chat desde la tarjeta (opcional) */ }) {
                    Icon(Icons.Default.Email, contentDescription = "Mensaje")
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Compartir")
                }
            }

            // 3. TEXTOS Y DESCRIPCIÓN
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                Text(
                    text = "${mascota.nombre} • ${mascota.especie}",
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