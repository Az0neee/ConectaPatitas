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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPublicar(
    onCancelar: () -> Unit,
    onPublicar: (String, String, String, Int?, String, String, String, List<Uri>) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var especie by remember { mutableStateOf("") }
    var raza by remember { mutableStateOf("") }
    var edad by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    var urisImagenes by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var cargando by remember { mutableStateOf(false) }

    val selectorMultipleDeFotos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
        onResult = { uris ->
            if (uris.isNotEmpty()) urisImagenes = uris
        }
    )

    val regionesYComunas = mapOf(
        "Metropolitana" to listOf("Santiago", "Maipú", "Puente Alto", "Providencia"),
        "Maule" to listOf("Talca", "Linares", "Curicó", "Cauquenes", "Longaví"),
        "Valparaíso" to listOf("Valparaíso", "Viña del Mar", "Quilpué")
    )

    var regionExpandida by remember { mutableStateOf(false) }
    var comunaExpandida by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dar en Adopción", fontWeight = FontWeight.Bold) },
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
                        val edadInt = edad.toIntOrNull()
                        onPublicar(nombre, especie, raza, edadInt, region, ciudad, descripcion, urisImagenes)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !cargando && nombre.isNotEmpty()
                ) {
                    if (cargando) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Subiendo mascota...")
                    } else {
                        Text("Publicar Mascota", fontWeight = FontWeight.Bold)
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

            // --- ZONA DE GALERÍA MÚLTIPLE ---
            if (urisImagenes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable(enabled = !cargando) {
                            selectorMultipleDeFotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text("Toca para elegir hasta 5 fotos", color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(urisImagenes) { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(enabled = !cargando) {
                                    selectorMultipleDeFotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Cambiar", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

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

            // --- CORRECCIÓN EN LOS SELECTORES ---
            ExposedDropdownMenuBox(expanded = regionExpandida && !cargando, onExpandedChange = { if(!cargando) regionExpandida = !regionExpandida }) {
                OutlinedTextField(
                    value = region,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Región") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpandida) },
                    modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = !cargando).fillMaxWidth()
                ) // ¡AQUÍ FALTABA ESTE PARÉNTESIS!

                ExposedDropdownMenu(expanded = regionExpandida, onDismissRequest = { regionExpandida = false }) {
                    regionesYComunas.keys.forEach { op -> DropdownMenuItem(text = { Text(op) }, onClick = { region = op; ciudad = ""; regionExpandida = false }) }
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
                ) // ¡AQUÍ FALTABA ESTE PARÉNTESIS Y SOBRABA UNA M EN EL MODIFIER!

                ExposedDropdownMenu(expanded = comunaExpandida, onDismissRequest = { comunaExpandida = false }) {
                    (regionesYComunas[region] ?: emptyList()).forEach { op -> DropdownMenuItem(text = { Text(op) }, onClick = { ciudad = op; comunaExpandida = false }) }
                }
            }

            OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth().height(120.dp), enabled = !cargando)

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}