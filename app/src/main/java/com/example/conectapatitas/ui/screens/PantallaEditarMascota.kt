package com.example.conectapatitas.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEditarMascota(
    mascota: Mascota,
    onCancelar: () -> Unit,
    onGuardar: (Mascota) -> Unit
) {
    val mascotaRepository = remember { SupabaseMascotaRepository() }

    var nombre by remember { mutableStateOf(mascota.nombre) }
    var especie by remember { mutableStateOf(mascota.especie) }
    var raza by remember { mutableStateOf(mascota.raza) }
    var edad by remember { mutableStateOf(mascota.edadMeses?.toString() ?: "") }
    var region by remember { mutableStateOf(mascota.region) }
    var ciudad by remember { mutableStateOf(mascota.ciudad) }
    var descripcion by remember { mutableStateOf(mascota.descripcion) }
    var estadoAdopcion by remember { mutableStateOf(mascota.estadoAdopcion ?: "disponible") }

    var cargando by remember { mutableStateOf(false) }
    var errorActualizando by remember { mutableStateOf(false) }

    val regionesYComunas = mapOf(
        "Metropolitana" to listOf("Santiago", "Maipú", "Puente Alto", "Providencia"),
        "Maule" to listOf("Talca", "Linares", "Curicó", "Cauquenes", "Longaví"),
        "Valparaíso" to listOf("Valparaíso", "Viña del Mar", "Quilpué")
    )

    var regionExpandida by remember { mutableStateOf(false) }
    var comunaExpandida by remember { mutableStateOf(false) }

    var estadoExpandido by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editar Publicación", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancelar, enabled = !cargando) {
                        Icon(Icons.Default.Close, contentDescription = "Cancelar")
                    }
                }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        cargando = true
                        errorActualizando = false

                        val edadInt = edad.toIntOrNull()

                        val mascotaActualizada = mascota.copy(
                            nombre = nombre,
                            especie = especie,
                            raza = raza,
                            edadMeses = edadInt,
                            region = region,
                            ciudad = ciudad,
                            descripcion = descripcion,
                            estadoAdopcion = estadoAdopcion
                        )

                        onGuardar(mascotaActualizada)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !cargando && nombre.isNotEmpty()
                ) {
                    if (cargando) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Guardando...")
                    } else {
                        Text("Guardar Cambios", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Mostrar fotos actuales (solo lectura por ahora)
            if (mascota.fotosUrl.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(mascota.fotosUrl) { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Estado de adopción
            Text("Estado de adopción", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            ExposedDropdownMenuBox(
                expanded = estadoExpandido && !cargando,
                onExpandedChange = { if (!cargando) estadoExpandido = !estadoExpandido }
            ) {
                OutlinedTextField(
                    value = if (estadoAdopcion == "disponible") "En adopción" else "Adoptado",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Estado") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = estadoExpandido) },
                    modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = !cargando).fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = estadoExpandido,
                    onDismissRequest = { estadoExpandido = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("En adopción") },
                        onClick = { estadoAdopcion = "disponible"; estadoExpandido = false }
                    )
                    DropdownMenuItem(
                        text = { Text("Adoptado") },
                        onClick = { estadoAdopcion = "adoptado"; estadoExpandido = false }
                    )
                }
            }

            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth(), enabled = !cargando)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = especie, onValueChange = { especie = it }, label = { Text("Especie") }, modifier = Modifier.weight(1f), enabled = !cargando)
                OutlinedTextField(value = raza, onValueChange = { raza = it }, label = { Text("Raza") }, modifier = Modifier.weight(1f), enabled = !cargando)
                OutlinedTextField(
                    value = edad,
                    onValueChange = { input -> if (input.all { it.isDigit() }) edad = input },
                    label = { Text("Meses") },
                    modifier = Modifier.weight(0.8f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !cargando
                )
            }

            ExposedDropdownMenuBox(expanded = regionExpandida && !cargando, onExpandedChange = { if(!cargando) regionExpandida = !regionExpandida }) {
                OutlinedTextField(
                    value = region,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Región") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpandida) },
                    modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = !cargando).fillMaxWidth()
                )

                ExposedDropdownMenu(expanded = regionExpandida, onDismissRequest = { regionExpandida = false }) {
                    regionesYComunas.keys.forEach { op ->
                        DropdownMenuItem(
                            text = { Text(op) },
                            onClick = { region = op; ciudad = ""; regionExpandida = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = comunaExpandida && !cargando, onExpandedChange = { if(!cargando && region.isNotEmpty()) comunaExpandida = !comunaExpandida }) {
                OutlinedTextField(
                    value = ciudad,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Comuna") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comunaExpandida) },
                    modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = !cargando && region.isNotEmpty()).fillMaxWidth()
                )

                ExposedDropdownMenu(expanded = comunaExpandida, onDismissRequest = { comunaExpandida = false }) {
                    (regionesYComunas[region] ?: emptyList()).forEach { op ->
                        DropdownMenuItem(
                            text = { Text(op) },
                            onClick = { ciudad = op; comunaExpandida = false }
                        )
                    }
                }
            }

            OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth().height(120.dp), enabled = !cargando)

            if (errorActualizando) {
                Text(
                    text = "Error al actualizar. Intenta nuevamente.",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
