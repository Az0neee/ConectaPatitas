package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.conectapatitas.data.repository.AuthRepository
import kotlinx.coroutines.launch

@Composable
fun PantallaLogin(onLoginExitoso: () -> Unit, onIrARegistro: () -> Unit) { // ¡NUEVO PARÁMETRO!
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    val authRepository = remember { AuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Título de la App
        Text(
            text = "Conecta Patitas",
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.Bold,
            fontSize = 48.sp,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Campos de texto
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo Electrónico") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (mensajeError.isNotEmpty()) {
            Text(text = mensajeError, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Botón de Ingresar
        Button(
            onClick = {
                if (email.isNotEmpty() && password.isNotEmpty()) {
                    cargando = true
                    coroutineScope.launch {
                        val exito = authRepository.iniciarSesion(email, password)
                        cargando = false
                        if (exito) onLoginExitoso() else mensajeError = "Credenciales incorrectas"
                    }
                } else {
                    mensajeError = "Llena todos los campos"
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = !cargando
        ) {
            if (cargando) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
            else Text("Ingresar", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ¡MODIFICADO! Botón para ir a crear cuenta
        TextButton(onClick = { onIrARegistro() }) {
            Text("¿No tienes cuenta? Regístrate aquí")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))

        // Botón de Google
        OutlinedButton(
            onClick = { /* Lógica de Google Sign In irá aquí */ },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Ingresar con Google")
        }
    }
}