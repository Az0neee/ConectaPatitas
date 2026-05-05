package com.example.conectapatitas.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import com.example.conectapatitas.ui.components.TarjetaMascota
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class TipoEdad(val label: String, val edadMinMeses: Int, val edadMaxMeses: Int?) {
    CUALQUIERA("Cualquiera", 0, null),
    CACHORRO("Cachorro (0-1 año)", 0, 12),
    JOVEN("Joven (1-3 años)", 12, 36),
    ADULTO("Adulto (3-8 años)", 36, 96),
    SENIOR("Senior (8+ años)", 96, null)
}

val regionesYComunas = mapOf(
    "Metropolitana" to listOf("Santiago", "Maipú", "Puente Alto", "Providencia"),
    "Maule" to listOf("Talca", "Linares", "Curicó", "Cauquenes", "Longaví"),
    "Valparaíso" to listOf("Valparaíso", "Viña del Mar", "Quilpué")
)

val especiesDisponibles = listOf("Perro", "Gato", "Conejo", "Hámster", "Ave", "Otro")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaBuscar(
    onVerPerfil: (Map<String, Any?>) -> Unit,
    onIniciarChat: (Map<String, Any?>) -> Unit
) {
    var textoBusqueda by remember { mutableStateOf("") }
    var pestañaSeleccionada by remember { mutableStateOf(0) }
    var mostrarFiltros by remember { mutableStateOf(false) }

    val mascotaRepository = remember { SupabaseMascotaRepository() }
    val authRepository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var resultadosMascotas by remember { mutableStateOf<List<Mascota>>(emptyList()) }
    var resultadosUsuarios by remember { mutableStateOf<List<Map<String, Any?>>>(emptyList()) }
    var cargando by remember { mutableStateOf(false) }
    var busquedaRealizada by remember { mutableStateOf(false) }

    var regionSeleccionada by remember { mutableStateOf("") }
    var ciudadSeleccionada by remember { mutableStateOf("") }
    var especieSeleccionada by remember { mutableStateOf("") }
    var razaSeleccionada by remember { mutableStateOf("") }
    var tipoEdadSeleccionado by remember { mutableStateOf(TipoEdad.CUALQUIERA) }

    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun ejecutarBusqueda() {
        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            delay(400)
            cargando = true
            busquedaRealizada = true
            try {
                if (pestañaSeleccionada == 0) {
                    resultadosMascotas = mascotaRepository.buscarMascotasAvanzado(
                        texto = textoBusqueda.ifEmpty { null },
                        region = regionSeleccionada.ifEmpty { null },
                        ciudad = ciudadSeleccionada.ifEmpty { null },
                        especie = especieSeleccionada.ifEmpty { null },
                        raza = razaSeleccionada.ifEmpty { null },
                        edadMin = tipoEdadSeleccionado.edadMinMeses,
                        edadMax = tipoEdadSeleccionado.edadMaxMeses
                    )
                } else {
                    if (textoBusqueda.isNotEmpty()) {
                        resultadosUsuarios = authRepository.buscarUsuariosPorUsernameParcial(textoBusqueda.trim())
                    } else {
                        resultadosUsuarios = emptyList()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            cargando = false
        }
    }

    LaunchedEffect(Unit) { ejecutarBusqueda() }

    LaunchedEffect(pestañaSeleccionada) {
        textoBusqueda = ""
        resultadosMascotas = emptyList()
        resultadosUsuarios = emptyList()
        busquedaRealizada = false
        ejecutarBusqueda()
    }

    var mascotaSeleccionada by remember { mutableStateOf<Mascota?>(null) }

    if (mascotaSeleccionada != null) {
        PantallaDetalleMascota(
            mascota = mascotaSeleccionada!!,
            onVolver = { mascotaSeleccionada = null },
            onContactar = { }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Buscar",
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SearchBarInstagram(
                    texto = textoBusqueda,
                    onTextoChange = {
                        textoBusqueda = it
                        ejecutarBusqueda()
                    },
                    placeholder = if (pestañaSeleccionada == 0) "Buscar mascotas..." else "Buscar usuario (ej: emilio#123)",
                    onSearch = { focusManager.clearFocus() }
                )
            }
            IconButton(onClick = { mostrarFiltros = !mostrarFiltros }) {
                BadgedBox(
                    badge = {
                        if (regionSeleccionada.isNotEmpty() || ciudadSeleccionada.isNotEmpty()
                            || especieSeleccionada.isNotEmpty() || razaSeleccionada.isNotEmpty()
                            || tipoEdadSeleccionado != TipoEdad.CUALQUIERA) {
                            Badge { Text("") }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Filtros",
                        tint = if (regionSeleccionada.isNotEmpty() || ciudadSeleccionada.isNotEmpty()
                            || especieSeleccionada.isNotEmpty() || razaSeleccionada.isNotEmpty()
                            || tipoEdadSeleccionado != TipoEdad.CUALQUIERA)
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        
        AnimatedVisibility(
            visible = mostrarFiltros,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            FiltrosPanel(
                regionSeleccionada = regionSeleccionada,
                ciudadSeleccionada = ciudadSeleccionada,
                especieSeleccionada = especieSeleccionada,
                razaSeleccionada = razaSeleccionada,
                tipoEdadSeleccionado = tipoEdadSeleccionado,
                onRegionChange = { regionSeleccionada = it; ejecutarBusqueda() },
                onCiudadChange = { ciudadSeleccionada = it; ejecutarBusqueda() },
                onEspecieChange = { especieSeleccionada = it; ejecutarBusqueda() },
                onRazaChange = { razaSeleccionada = it; ejecutarBusqueda() },
                onTipoEdadChange = { tipoEdadSeleccionado = it; ejecutarBusqueda() },
                onLimpiarFiltros = {
                    regionSeleccionada = ""
                    ciudadSeleccionada = ""
                    especieSeleccionada = ""
                    razaSeleccionada = ""
                    tipoEdadSeleccionado = TipoEdad.CUALQUIERA
                    ejecutarBusqueda()
                },
                mostrarFiltrosMascotas = pestañaSeleccionada == 0
            )
        }

        TabRow(selectedTabIndex = pestañaSeleccionada) {
            Tab(
                selected = pestañaSeleccionada == 0,
                onClick = { pestañaSeleccionada = 0 },
                text = { Text("Mascotas") },
                icon = { Icon(Icons.Default.Pets, null) }
            )
            Tab(
                selected = pestañaSeleccionada == 1,
                onClick = { pestañaSeleccionada = 1 },
                text = { Text("Personas") },
                icon = { Icon(Icons.Default.Person, null) }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                cargando -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                busquedaRealizada && pestañaSeleccionada == 0 && resultadosMascotas.isEmpty() -> {
                    EmptyState(icon = Icons.Default.Pets, titulo = "No se encontraron mascotas", subtitulo = "Prueba con otros filtros")
                }
                busquedaRealizada && pestañaSeleccionada == 1 && resultadosUsuarios.isEmpty() -> {
                    EmptyState(icon = Icons.Default.Person, titulo = "No se encontraron personas", subtitulo = "Prueba con otros filtros")
                }
                else -> {
                    if (pestañaSeleccionada == 0) {
                        if (resultadosMascotas.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(resultadosMascotas) { mascota ->
                                    TarjetaMascota(
                                        mascota = mascota,
                                        isLiked = false,
                                        alHacerClic = { mascotaSeleccionada = mascota },
                                        onLike = { },
                                        onShare = { }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(resultadosUsuarios) { usuario ->
                                TarjetaUsuario(
                                    usuario = usuario,
                                    onClickPerfil = { onVerPerfil(usuario) },
                                    onClickChat = { onIniciarChat(usuario) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchBarInstagram(
    texto: String,
    onTextoChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onTextoChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onTextoChange("") }, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Clear, null, modifier = Modifier.size(16.dp))
                }
            }
        },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch() }),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltrosPanel(
    regionSeleccionada: String,
    ciudadSeleccionada: String,
    especieSeleccionada: String,
    razaSeleccionada: String,
    tipoEdadSeleccionado: TipoEdad,
    onRegionChange: (String) -> Unit,
    onCiudadChange: (String) -> Unit,
    onEspecieChange: (String) -> Unit,
    onRazaChange: (String) -> Unit,
    onTipoEdadChange: (TipoEdad) -> Unit,
    onLimpiarFiltros: () -> Unit,
    mostrarFiltrosMascotas: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtros", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onLimpiarFiltros) { Text("Limpiar") }
            }

            var regionExpandida by remember { mutableStateOf(false) }
            var comunaExpandida by remember { mutableStateOf(false) }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = regionExpandida,
                    onExpandedChange = { regionExpandida = !regionExpandida },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = regionSeleccionada,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Región") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpandida) },
                        modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = regionExpandida, onDismissRequest = { regionExpandida = false }) {
                        DropdownMenuItem(text = { Text("Cualquiera") }, onClick = { onRegionChange(""); regionExpandida = false })
                        regionesYComunas.keys.forEach { op ->
                            DropdownMenuItem(text = { Text(op) }, onClick = { onRegionChange(op); regionExpandida = false })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = comunaExpandida,
                    onExpandedChange = { if (regionSeleccionada.isNotEmpty()) comunaExpandida = !comunaExpandida },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = ciudadSeleccionada,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Comuna") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comunaExpandida) },
                        modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        enabled = regionSeleccionada.isNotEmpty()
                    )
                    ExposedDropdownMenu(expanded = comunaExpandida, onDismissRequest = { comunaExpandida = false }) {
                        DropdownMenuItem(text = { Text("Cualquiera") }, onClick = { onCiudadChange(""); comunaExpandida = false })
                        (regionesYComunas[regionSeleccionada] ?: emptyList()).forEach { op ->
                            DropdownMenuItem(text = { Text(op) }, onClick = { onCiudadChange(op); comunaExpandida = false })
                        }
                    }
                }
            }

            if (mostrarFiltrosMascotas) {
                Text("Especie", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = especieSeleccionada.isEmpty(),
                            onClick = { onEspecieChange("") },
                            label = { Text("Todas") }
                        )
                    }
                    items(especiesDisponibles) { especie ->
                        FilterChip(
                            selected = especieSeleccionada == especie,
                            onClick = { onEspecieChange(if (especieSeleccionada == especie) "" else especie) },
                            label = { Text(especie) }
                        )
                    }
                }

                OutlinedTextField(
                    value = razaSeleccionada,
                    onValueChange = onRazaChange,
                    label = { Text("Raza (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = {
                        if (razaSeleccionada.isNotEmpty()) {
                            IconButton(onClick = { onRazaChange("") }) { Icon(Icons.Default.Clear, null) }
                        }
                    }
                )

                Text("Edad", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TipoEdad.entries) { tipo ->
                        FilterChip(
                            selected = tipoEdadSeleccionado == tipo,
                            onClick = { onTipoEdadChange(tipo) },
                            label = { Text(tipo.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, subtitulo: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TarjetaUsuario(usuario: Map<String, Any?>, onClickPerfil: () -> Unit, onClickChat: () -> Unit) {
    val nombre = usuario["nombre"] as? String ?: "Usuario"
    val region = usuario["region"] as? String ?: ""
    val ciudad = usuario["ciudad"] as? String ?: ""
    val biografia = usuario["biografia"] as? String ?: ""
    val avatarUrl = usuario["avatar_url"] as? String ?: ""
    val username = usuario["username"] as? String ?: ""

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onClickPerfil() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberAsyncImagePainter(
                        model = avatarUrl.ifEmpty { "https://ui-avatars.com/api/?name=${nombre.replace(" ", "+")}&background=random&color=fff&size=128" }
                    ),
                    contentDescription = "Avatar de $nombre",
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (username.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("($username)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (region.isNotEmpty() || ciudad.isNotEmpty()) {
                        Text("📍 $ciudad, $region", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (biografia.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(biografia, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onClickChat,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("💬 Enviar mensaje", fontWeight = FontWeight.Medium)
            }
        }
    }
}
