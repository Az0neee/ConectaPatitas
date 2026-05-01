package com.example.conectapatitas.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPublicar(
    onCancelar: () -> Unit,
    onPublicar: (String, String, String, String, String, String, Uri?) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var especie by remember { mutableStateOf("") }
    var raza by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var uriImagen by remember { mutableStateOf<Uri?>(null) }

    // NUEVO: Estado para controlar el indicador de carga
    var cargando by remember { mutableStateOf(false) }

    val selectorDeFotos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uriImagen = uri }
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
                        cargando = true // Activamos la ruedita de carga
                        onPublicar(nombre, especie, raza, region, ciudad, descripcion, uriImagen)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    enabled = !cargando && nombre.isNotEmpty() // Solo habilitado si no carga y hay nombre
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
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

            // Zona de Carga de Foto
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable(enabled = !cargando) {
                        selectorDeFotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (uriImagen != null) {
                    AsyncImage(
                        model = uriImagen,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text("Toca para subir una foto", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // CAMPOS DE TEXTO (Se bloquean cuando 'cargando' es true)
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !cargando
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = especie,
                    onValueChange = { especie = it },
                    label = { Text("Especie") },
                    modifier = Modifier.weight(1f),
                    enabled = !cargando
                )
                OutlinedTextField(
                    value = raza,
                    onValueChange = { raza = it },
                    label = { Text("Raza") },
                    modifier = Modifier.weight(1f),
                    enabled = !cargando
                )
            }

            // SELECTORES (Se bloquean cuando 'cargando' es true)
            ExposedDropdownMenuBox(
                expanded = regionExpandida && !cargando,
                onExpandedChange = { if(!cargando) regionExpandida = !regionExpandida }
            ) {
                OutlinedTextField(
                    value = region,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Región") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpandida) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    enabled = !cargando
                )
                ExposedDropdownMenu(expanded = regionExpandida, onDismissRequest = { regionExpandida = false }) {
                    regionesYComunas.keys.forEach { op ->
                        DropdownMenuItem(text = { Text(op) }, onClick = { region = op; ciudad = ""; regionExpandida = false })
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = comunaExpandida && !cargando,
                onExpandedChange = { if(!cargando && region.isNotEmpty()) comunaExpandida = !comunaExpandida }
            ) {
                OutlinedTextField(
                    value = ciudad,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Comuna") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comunaExpandida) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    enabled = !cargando && region.isNotEmpty()
                )
                ExposedDropdownMenu(expanded = comunaExpandida, onDismissRequest = { comunaExpandida = false }) {
                    (regionesYComunas[region] ?: emptyList()).forEach { op ->
                        DropdownMenuItem(text = { Text(op) }, onClick = { ciudad = op; comunaExpandida = false })
                    }
                }
            }

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                enabled = !cargando
            )

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}