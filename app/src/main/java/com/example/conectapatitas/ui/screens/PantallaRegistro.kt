package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.conectapatitas.data.repository.SupabaseAuthRepository // Importación actualizada

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRegistro(onRegistroExitoso: () -> Unit, onVolver: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }

    var cargando by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }

    // Cambiado al nuevo repositorio
    val authRepository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear Cuenta") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.Default.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Ingresa tus datos para unirte a Conecta Patitas", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre Completo") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo Electrónico") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Contraseña (mínimo 6 letras)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono de contacto") }, placeholder = { Text("+56 9...") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Región") }, placeholder = { Text("Ej: Maule") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = ciudad, onValueChange = { ciudad = it }, label = { Text("Ciudad") }, placeholder = { Text("Ej: Linares") }, modifier = Modifier.weight(1f))
            }

            if (mensajeError.isNotEmpty()) {
                Text(text = mensajeError, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (nombre.isNotEmpty() && email.isNotEmpty() && password.length >= 6) {
                        cargando = true
                        coroutineScope.launch {
                            val exito = authRepository.registrarUsuarioCompleto(email, password, nombre, telefono, region, ciudad)
                            cargando = false
                            if (exito) onRegistroExitoso() else mensajeError = "Error al registrar. Intenta de nuevo."
                        }
                    } else {
                        mensajeError = "Por favor llena todos los datos (Contraseña min. 6 caracteres)"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !cargando
            ) {
                if (cargando) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                else Text("Registrarme", fontWeight = FontWeight.Bold)
            }
        }
    }
}