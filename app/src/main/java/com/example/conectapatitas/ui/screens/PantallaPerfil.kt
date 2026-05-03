package com.example.conectapatitas.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.conectapatitas.data.model.Mascota
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
import com.example.conectapatitas.data.repository.SupabaseMascotaRepository
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class VistaConfig {
    NINGUNA, MENU_PRINCIPAL, EDITAR_PERFIL, SEGURIDAD, CAMBIAR_USERNAME
}

private var cacheNombrePerfil: String? = null
private var cacheBioPerfil: String? = null
private var cacheUbicacionPerfil: String? = null
private var cacheAvatarPerfil: String? = null
private var cacheMascotasPerfil: List<Mascota>? = null

@Composable
fun PantallaPerfil(onCerrarSesion: () -> Unit) {
    var vistaActual by remember { mutableStateOf(VistaConfig.NINGUNA) }
    var mostrarDialogoSalir by remember { mutableStateOf(false) }
    var mascotaSeleccionada by remember { mutableStateOf<Mascota?>(null) }
    var mascotaAEditar by remember { mutableStateOf<Mascota?>(null) }

    val authRepository = remember { SupabaseAuthRepository() }
    val mascotaRepository = remember { SupabaseMascotaRepository() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var nombreUsuario by remember { mutableStateOf(cacheNombrePerfil ?: "Cargando...") }
    var biografia by remember { mutableStateOf(cacheBioPerfil ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31") }
    var ubicacion by remember { mutableStateOf(cacheUbicacionPerfil ?: "") }
    var avatarUrl by remember { mutableStateOf<String?>(cacheAvatarPerfil) }
    var username by remember { mutableStateOf("") }
    var usernameCambiado by remember { mutableStateOf(false) }
    var misMascotas by remember { mutableStateOf<List<Mascota>>(cacheMascotasPerfil ?: emptyList()) }

    var cargandoPerfil by remember { mutableStateOf(cacheMascotasPerfil == null) }
    var pullDesplazamiento by remember { mutableStateOf(0f) }
    val limiteRecarga = 150f

    BackHandler(enabled = vistaActual != VistaConfig.NINGUNA || mascotaSeleccionada != null || mascotaAEditar != null) {
        if (mascotaAEditar != null) mascotaAEditar = null
        else if (mostrarDialogoSalir) mostrarDialogoSalir = false
        else if (mascotaSeleccionada != null) mascotaSeleccionada = null
        else if (vistaActual == VistaConfig.EDITAR_PERFIL || vistaActual == VistaConfig.SEGURIDAD) vistaActual = VistaConfig.MENU_PRINCIPAL
        else vistaActual = VistaConfig.NINGUNA
    }

    val recargarPerfilCompleto = {
        coroutineScope.launch {
            val datos = authRepository.obtenerDatosUsuario()
            if (datos != null) {
                nombreUsuario = datos["nombre"] as? String ?: "Usuario"
                biografia = datos["biografia"] as? String ?: "Amante de los animales \uD83D\uDC36\uD83D\uDC31"
                avatarUrl = datos["avatar_url"] as? String
                username = datos["username"] as? String ?: ""
                usernameCambiado = datos["username_cambiado"] as? Boolean ?: false
                val ciudad = datos["ciudad"] as? String ?: ""
                val region = datos["region"] as? String ?: ""
                ubicacion = if (ciudad.isNotEmpty()) "\uD83D\uDF0D $ciudad, $region" else ""
                cacheNombrePerfil = nombreUsuario
                cacheBioPerfil = biografia
                cacheAvatarPerfil = avatarUrl
                cacheUbicacionPerfil = ubicacion
            }
            val miId = supabase.auth.currentUserOrNull()?.id
            if (miId != null) {
                val todasLasMascotas = mascotaRepository.obtenerTodasLasMascotas()
                val filtradas = todasLasMascotas.filter { it.idPublicador == miId }
                misMascotas = filtradas
                cacheMascotasPerfil = filtradas
            }
            cargandoPerfil = false
            pullDesplazamiento = 0f
        }
    }

    LaunchedEffect(Unit) { recargarPerfilCompleto() }

    val conexionScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullDesplazamiento > 0f && available.y < 0f) {
                    pullDesplazamiento = maxOf(0f, pullDesplazamiento + (available.y * 0.5f))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && !cargandoPerfil) {
                    pullDesplazamiento += available.y * 0.5f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDesplazamiento > limiteRecarga && !cargandoPerfil) {
                    cargandoPerfil = true
                    recargarPerfilCompleto()
                } else {
                    pullDesplazamiento = 0f
                }
                return Velocity.Zero
            }
        }
    }

    if (mascotaAEditar != null) {
        PantallaEditarPublicacion(mascota = mascotaAEditar!!, onVolver = { mascotaAEditar = null }, onGuardar = { mascotaActualizada ->
            misMascotas = misMascotas.map { if (it.id == mascotaActualizada.id) mascotaActualizada else it }
            cacheMascotasPerfil = misMascotas
            mascotaSeleccionada = mascotaActualizada
            mascotaAEditar = null
            Toast.makeText(context, "Publicación actualizada", Toast.LENGTH_SHORT).show()
        })
    } else if (mascotaSeleccionada != null) {
        PantallaMiPublicacion(mascota = mascotaSeleccionada!!, onVolver = { mascotaSeleccionada = null }, onEditar = { mascotaAEditar = mascotaSeleccionada })
    } else if (vistaActual == VistaConfig.EDITAR_PERFIL) {
        PantallaEditarPerfil(
            nombreActual = nombreUsuario, bioActual = biografia, avatarActual = avatarUrl, authRepository = authRepository,
            onVolver = { vistaActual = VistaConfig.MENU_PRINCIPAL },
            onGuardado = { nuevoNombre, nuevaBio, nuevoAvatar ->
                nombreUsuario = nuevoNombre
                biografia = nuevaBio
                if (nuevoAvatar != null) avatarUrl = nuevoAvatar
                cacheNombrePerfil = nuevoNombre
                cacheBioPerfil = nuevaBio
                if (nuevoAvatar != null) cacheAvatarPerfil = nuevoAvatar
                vistaActual = VistaConfig.MENU_PRINCIPAL
                Toast.makeText(context, "Perfil actualizado", Toast.LENGTH_SHORT).show()
            }
        )
    } else if (vistaActual == VistaConfig.SEGURIDAD) {
        PantallaSeguridad(authRepository = authRepository, onVolver = { vistaActual = VistaConfig.MENU_PRINCIPAL })
    } else if (vistaActual == VistaConfig.CAMBIAR_USERNAME) {
        PantallaCambiarUsername(
            usernameActual = username,
            authRepository = authRepository,
            onVolver = { vistaActual = VistaConfig.MENU_PRINCIPAL },
            onUsernameCambiado = { nuevoUsername ->
                username = nuevoUsername
                usernameCambiado = true
                vistaActual = VistaConfig.MENU_PRINCIPAL
                Toast.makeText(context, "Username actualizado", Toast.LENGTH_SHORT).show()
            }
        )
    } else if (vistaActual == VistaConfig.MENU_PRINCIPAL) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vistaActual = VistaConfig.NINGUNA }) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                Text("Configuración", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Editar Perfil", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Cambia tu foto, nombre y biografía") },
                leadingContent = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.clickable { vistaActual = VistaConfig.EDITAR_PERFIL }
            )
            ListItem(
                headlineContent = { Text("Seguridad y Contraseña", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Gestiona el acceso a tu cuenta") },
                leadingContent = { Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.clickable { vistaActual = VistaConfig.SEGURIDAD }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))
            ListItem(
                headlineContent = { Text("Cerrar Sesión", color = Color.Red, fontWeight = FontWeight.Bold) },
                leadingContent = { Icon(Icons.Default.ExitToApp, null, tint = Color.Red) },
                modifier = Modifier.clickable { mostrarDialogoSalir = true }
            )
        }
        if (mostrarDialogoSalir) {
            AlertDialog(
                onDismissRequest = { mostrarDialogoSalir = false }, title = { Text("Cerrar Sesión") },
                text = { Text("¿Seguro que quieres salir de AdoptaPatitas?") },
                confirmButton = { TextButton(onClick = { coroutineScope.launch {
                    cacheNombrePerfil = null; cacheBioPerfil = null; cacheAvatarPerfil = null; cacheMascotasPerfil = null
                    authRepository.cerrarSesion(); onCerrarSesion()
                } }) { Text("Sí, salir", color = Color.Red) } },
                dismissButton = { TextButton(onClick = { mostrarDialogoSalir = false }) { Text("Cancelar") } }
            )
        }
    } else {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(conexionScroll)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.height(32.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        if (username.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                Text(
                                    text = username, 
                                    fontWeight = FontWeight.Bold, 
                                    fontSize = 22.sp, 
                                    color = MaterialTheme.colorScheme.primary, 
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!usernameCambiado) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AssistChip(onClick = { vistaActual = VistaConfig.CAMBIAR_USERNAME }, label = { Text("Cambiar", fontSize = 10.sp) }, modifier = Modifier.height(24.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(95.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                if (!avatarUrl.isNullOrEmpty()) {
                                    AsyncImage(model = avatarUrl, contentDescription = "Foto de perfil", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    Icon(Icons.Default.Person, null, modifier = Modifier.size(50.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            IconButton(
                                onClick = { vistaActual = VistaConfig.MENU_PRINCIPAL },
                                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(32.dp).background(MaterialTheme.colorScheme.surface, CircleShape).padding(2.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Settings, contentDescription = "Configuración", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = nombreUsuario, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
                        if (ubicacion.isNotEmpty()) Text(text = ubicacion, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${misMascotas.size}", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Text("Publicados", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("0", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Text("Adoptados", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                    Text(text = biografia, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
                }
                HorizontalDivider(thickness = 0.5.dp)
                if (misMascotas.isEmpty() && !cargandoPerfil) {
                    Box(modifier = Modifier.fillMaxSize().weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                        Text("Aún no has publicado mascotas.", color = Color.Gray)
                    }
                } else if (misMascotas.isNotEmpty()) {
                    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(1.dp)) {
                        items(count = misMascotas.size) { index ->
                            val mascota = misMascotas[index]
                            AsyncImage(
                                model = mascota.fotosUrl.firstOrNull() ?: "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg",
                                contentDescription = "Publicación",
                                modifier = Modifier.aspectRatio(1f).padding(1.dp).background(Color.LightGray).clickable { mascotaSeleccionada = mascota },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-60 + minOf(1f, pullDesplazamiento / limiteRecarga) * 76).dp),
                shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                    if (cargandoPerfil) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", modifier = Modifier.size(24.dp).rotate(pullDesplazamiento / 2.5f), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaEditarPerfil(nombreActual: String, bioActual: String, avatarActual: String?, authRepository: SupabaseAuthRepository, onVolver: () -> Unit, onGuardado: (String, String, String?) -> Unit) {
    var nombre by remember { mutableStateOf(nombreActual) }
    var bio by remember { mutableStateOf(bioActual) }
    var nuevaUriFoto by remember { mutableStateOf<Uri?>(null) }
    var guardando by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val selectorFoto = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? -> nuevaUriFoto = uri }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver, enabled = !guardando) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
            Text("Editar Perfil", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(24.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(enabled = !guardando) { selectorFoto.launch("image/*") }, contentAlignment = Alignment.Center) {
                if (nuevaUriFoto != null) {
                    AsyncImage(model = nuevaUriFoto, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else if (!avatarActual.isNullOrEmpty()) {
                    AsyncImage(model = avatarActual, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { selectorFoto.launch("image/*") }, enabled = !guardando) { Text("Cambiar foto de perfil") }
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth(), enabled = !guardando)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biografía") }, modifier = Modifier.fillMaxWidth().height(120.dp), maxLines = 4, enabled = !guardando)
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = {
                guardando = true
                coroutineScope.launch {
                    authRepository.actualizarNombre(nombre)
                    authRepository.actualizarBiografia(bio)
                    var urlFinalFoto: String? = null
                    if (nuevaUriFoto != null) { urlFinalFoto = authRepository.subirFotoPerfil(context, nuevaUriFoto!!) }
                    onGuardado(nombre, bio, urlFinalFoto)
                    guardando = false
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), enabled = !guardando && nombre.isNotBlank()) {
                if (guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Guardar Perfil", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun PantallaSeguridad(authRepository: SupabaseAuthRepository, onVolver: () -> Unit) {
    var passAntigua by remember { mutableStateOf("") }
    var nuevaPass by remember { mutableStateOf("") }
    var confirmarPass by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var tieneContrasena by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val user = supabase.auth.currentUserOrNull()
        val proveedores = user?.appMetadata?.get("providers")?.toString() ?: ""
        tieneContrasena = proveedores.contains("email")
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver, enabled = !cargando) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
            Text("Seguridad", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }
        Column(modifier = Modifier.padding(24.dp)) {
            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(60.dp).align(Alignment.CenterHorizontally), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Gestión de contraseña", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (!tieneContrasena) {
                Text("Iniciaste sesión con Google. Crea una contraseña ahora para poder acceder con tu correo en el futuro.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            } else {
                Text("Cambia tu contraseña actual por una nueva para mantener tu cuenta segura.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            if (tieneContrasena) {
                OutlinedTextField(value = passAntigua, onValueChange = { passAntigua = it }, label = { Text("Contraseña antigua") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !cargando)
                Spacer(modifier = Modifier.height(16.dp))
            }
            OutlinedTextField(value = nuevaPass, onValueChange = { nuevaPass = it }, label = { Text("Nueva contraseña") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !cargando)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = confirmarPass, onValueChange = { confirmarPass = it }, label = { Text("Confirmar nueva contraseña") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !cargando)
            Spacer(modifier = Modifier.height(32.dp))
            val coinciden = nuevaPass.isNotEmpty() && nuevaPass == confirmarPass
            val camposLlenos = if (tieneContrasena) passAntigua.isNotEmpty() && coinciden else coinciden
            Button(onClick = {
                cargando = true
                coroutineScope.launch {
                    if (tieneContrasena) {
                        val email = supabase.auth.currentUserOrNull()?.email ?: ""
                        val passCorrecta = authRepository.iniciarSesion(email, passAntigua)
                        if (!passCorrecta) {
                            Toast.makeText(context, "La contraseña antigua es incorrecta", Toast.LENGTH_LONG).show()
                            cargando = false
                            return@launch
                        }
                    }
                    val exito = authRepository.actualizarContrasena(nuevaPass)
                    cargando = false
                    if (exito) {
                        tieneContrasena = true
                        Toast.makeText(context, "Contraseña guardada exitosamente", Toast.LENGTH_LONG).show()
                        onVolver()
                    } else {
                        Toast.makeText(context, "Error al actualizar la contraseña.", Toast.LENGTH_LONG).show()
                    }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), enabled = camposLlenos && !cargando) {
                if (cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Guardar Contraseña", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun PantallaMiPublicacion(mascota: Mascota, onVolver: () -> Unit, onEditar: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
            Text("Mi Publicación", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                val listState = rememberLazyListState()
                LazyRow(state = listState, modifier = Modifier.fillMaxSize()) {
                    if (mascota.fotosUrl.isEmpty()) {
                        item { AsyncImage(model = "https://chmzyayfpbasjgnbxwam.supabase.co/storage/v1/object/public/mascotas-fotos/default.jpg", contentDescription = "Foto por defecto", modifier = Modifier.fillParentMaxWidth().fillMaxHeight(), contentScale = ContentScale.Crop) }
                    } else {
                        items(count = mascota.fotosUrl.size) { index -> AsyncImage(model = mascota.fotosUrl[index], contentDescription = "Foto de ${mascota.nombre}", modifier = Modifier.fillParentMaxWidth().fillMaxHeight(), contentScale = ContentScale.Crop) }
                    }
                }
                if (mascota.fotosUrl.size > 1) {
                    val currentIndex by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("$currentIndex / ${mascota.fotosUrl.size}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
                        Icon(Icons.Default.Favorite, contentDescription = "Me gusta", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text(text = "${mascota.likes ?: 0}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mascota.nombre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${mascota.ciudad}, ${mascota.region}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(60.dp))
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    SuggestionChip(onClick = { }, label = { Text(mascota.especie.replaceFirstChar { it.uppercase() }) }, icon = { Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(16.dp)) })
                    Spacer(modifier = Modifier.width(8.dp))
                    if (mascota.raza.isNotEmpty()) { SuggestionChip(onClick = { }, label = { Text(mascota.raza) }) }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (mascota.edadMeses != null && mascota.edadMeses > 0) { SuggestionChip(onClick = { }, label = { Text("${mascota.edadMeses} meses") }, icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) }) }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = "Descripción", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = mascota.descripcion, style = MaterialTheme.typography.bodyLarge, lineHeight = 24.sp)
                Spacer(modifier = Modifier.height(40.dp))
                Button(onClick = onEditar, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Editar Publicación", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun PantallaEditarPublicacion(mascota: Mascota, onVolver: () -> Unit, onGuardar: (Mascota) -> Unit) {
    var nombre by remember { mutableStateOf(mascota.nombre) }
    var raza by remember { mutableStateOf(mascota.raza) }
    var edad by remember { mutableStateOf(mascota.edadMeses?.toString() ?: "") }
    var descripcion by remember { mutableStateOf(mascota.descripcion) }
    var guardando by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver, enabled = !guardando) { Icon(Icons.Default.Close, contentDescription = "Cancelar") }
            Text("Editar Mascota", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre de la mascota") }, modifier = Modifier.fillMaxWidth(), enabled = !guardando)
            OutlinedTextField(value = raza, onValueChange = { raza = it }, label = { Text("Raza") }, modifier = Modifier.fillMaxWidth(), enabled = !guardando)
            OutlinedTextField(value = edad, onValueChange = { edad = it.filter { char -> char.isDigit() } }, label = { Text("Edad en meses") }, modifier = Modifier.fillMaxWidth(), enabled = !guardando)
            OutlinedTextField(value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth().height(150.dp), maxLines = 5, enabled = !guardando)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = {
                guardando = true
                coroutineScope.launch {
                    try {
                        val updateBody = buildJsonObject {
                            put("nombre", nombre)
                            put("raza", raza)
                            put("edad_meses", edad.toIntOrNull() ?: 0)
                            put("descripcion", descripcion)
                        }
                        supabase.postgrest.from("mascotas").update(updateBody) { filter { eq("id", mascota.id) } }
                        val mascotaActualizada = mascota.copy(nombre = nombre, raza = raza, edadMeses = edad.toIntOrNull() ?: 0, descripcion = descripcion)
                        onGuardar(mascotaActualizada)
                    } catch (e: Exception) { e.printStackTrace() } finally { guardando = false }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), enabled = !guardando && nombre.isNotBlank() && descripcion.isNotBlank()) {
                if (guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun PantallaCambiarUsername(usernameActual: String, authRepository: SupabaseAuthRepository, onVolver: () -> Unit, onUsernameCambiado: (String) -> Unit) {
    var nuevoUsername by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var exito by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver, enabled = !guardando) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
            Text("Cambiar Username", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }
        Spacer(modifier = Modifier.height(32.dp))
        Icon(Icons.Default.Person, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Tu username actual es:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(usernameActual, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Elige un nuevo username. Esta acción solo se puede realizar una vez.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = nuevoUsername, onValueChange = {
            val filtrado = it.lowercase().replace(Regex("[^a-z0-9_]"), "")
            nuevoUsername = filtrado
            error = ""
        }, label = { Text("Nuevo username") }, prefix = { Text("") }, supportingText = { Text("Solo letras minúsculas, números y guiones bajos") }, isError = error.isNotEmpty(), singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !guardando && !exito)
        if (error.isNotEmpty()) { Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = {
            if (nuevoUsername.length < 3) { error = "El username debe tener al menos 3 caracteres"; return@Button }
            guardando = true
            coroutineScope.launch {
                val usernameCompleto = "$nuevoUsername#${(100000..999999).random()}"
                val exitoCambio = authRepository.cambiarUsername(usernameCompleto)
                guardando = false
                if (exitoCambio) { exito = true; onUsernameCambiado(usernameCompleto) }
                else { error = "Ese username ya está en uso. Elige otro." }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), enabled = !guardando && !exito && nuevoUsername.isNotEmpty()) {
            if (guardando) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            else Text("Guardar Username", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        if (exito) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("¡Username actualizado exitosamente!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
