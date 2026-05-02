package com.example.conectapatitas.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.conectapatitas.data.repository.SupabaseAuthRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRecuperar(onVolver: () -> Unit) {
    // Control de flujo: 1 (Correo) -> 2 (OTP) -> 3 (Nuevas Contraseñas)
    var paso by remember { mutableIntStateOf(1) }

    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var nuevaPassword by remember { mutableStateOf("") }
    var confirmarPassword by remember { mutableStateOf("") }

    var passwordVisible1 by remember { mutableStateOf(false) }
    var passwordVisible2 by remember { mutableStateOf(false) }

    var cargando by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }
    var mensajeExito by remember { mutableStateOf("") }

    val authRepository = remember { SupabaseAuthRepository() }
    val coroutineScope = rememberCoroutineScope()

    // --- MAGIA DEL BOTÓN FÍSICO DE ATRÁS ---
    BackHandler {
        when (paso) {
            3 -> { paso = 2; mensajeError = ""; mensajeExito = "" }
            2 -> { paso = 1; mensajeError = ""; mensajeExito = "" }
            else -> onVolver() // Vuelve al login
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recuperar Cuenta", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        when (paso) {
                            3 -> { paso = 2; mensajeError = ""; mensajeExito = "" }
                            2 -> { paso = 1; mensajeError = ""; mensajeExito = "" }
                            else -> onVolver()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 24.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Sistema de notificaciones
            if (mensajeError.isNotEmpty()) {
                Text(text = mensajeError, color = MaterialTheme.colorScheme.error, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp), textAlign = TextAlign.Center)
            }
            if (mensajeExito.isNotEmpty()) {
                Text(text = mensajeExito, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp), textAlign = TextAlign.Center)
            }

            // Animación al cambiar entre los pasos
            AnimatedContent(
                targetState = paso,
                label = "transicion_pasos",
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInHorizontally(tween(300)) { fullWidth -> fullWidth } togetherWith
                                slideOutHorizontally(tween(300)) { fullWidth -> -fullWidth }
                    } else {
                        slideInHorizontally(tween(300)) { fullWidth -> -fullWidth } togetherWith
                                slideOutHorizontally(tween(300)) { fullWidth -> fullWidth }
                    }
                }
            ) { pasoActual ->

                when (pasoActual) {
                    1 -> {
                        // ==============================
                        // PASO 1: INGRESAR EL CORREO
                        // ==============================
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Te enviaremos un código de 8 dígitos a tu correo electrónico para verificar tu identidad.",
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 24.dp)
                            )

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Correo Electrónico") },
                                leadingIcon = { Icon(Icons.Default.Email, null) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = {
                                    if (email.isNotEmpty()) {
                                        cargando = true
                                        mensajeError = ""
                                        coroutineScope.launch {
                                            val exito = authRepository.enviarCodigoRecuperacion(email)
                                            cargando = false
                                            if (exito) {
                                                paso = 2
                                                mensajeExito = "¡Código enviado! Revisa tu bandeja de entrada o spam."
                                            } else {
                                                mensajeError = "No se pudo enviar el correo. Verifica tu dirección."
                                            }
                                        }
                                    } else {
                                        mensajeError = "Por favor ingresa tu correo."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                enabled = !cargando
                            ) {
                                if (cargando) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                                else Text("Enviar Código", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }

                    2 -> {
                        // ==============================
                        // PASO 2: INGRESAR OTP (8 Dígitos)
                        // ==============================
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Ingresa el código de 8 dígitos enviado a:\n$email",
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 24.dp)
                            )

                            // Componente de 8 Casillas Profesionales
                            BasicTextField(
                                value = otp,
                                onValueChange = { if (it.length <= 8) otp = it },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                decorationBox = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        repeat(8) { index ->
                                            val char = if (index >= otp.length) "" else otp[index].toString()
                                            Box(
                                                modifier = Modifier
                                                    // Tamaño ajustado para que quepan 8 en la pantalla
                                                    .size(40.dp)
                                                    .border(
                                                        width = 2.dp,
                                                        color = if (otp.length == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = char, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = {
                                    if (otp.length == 8) {
                                        paso = 3
                                        mensajeError = ""
                                        mensajeExito = ""
                                    } else {
                                        mensajeError = "Por favor ingresa los 8 números completos."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Verificar Código", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }

                    3 -> {
                        // ==============================
                        // PASO 3: NUEVA CONTRASEÑA X2
                        // ==============================
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "¡Código correcto!\nCrea tu nueva contraseña.",
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 24.dp)
                            )

                            OutlinedTextField(
                                value = nuevaPassword,
                                onValueChange = { nuevaPassword = it },
                                label = { Text("Nueva Contraseña") },
                                leadingIcon = { Icon(Icons.Default.Lock, null) },
                                trailingIcon = {
                                    val imagen = if (passwordVisible1) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                    IconButton(onClick = { passwordVisible1 = !passwordVisible1 }) {
                                        Icon(imageVector = imagen, contentDescription = "Mostrar contraseña")
                                    }
                                },
                                visualTransformation = if (passwordVisible1) VisualTransformation.None else PasswordVisualTransformation(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedTextField(
                                value = confirmarPassword,
                                onValueChange = { confirmarPassword = it },
                                label = { Text("Confirmar Contraseña") },
                                leadingIcon = { Icon(Icons.Default.Lock, null) },
                                trailingIcon = {
                                    val imagen = if (passwordVisible2) Icons.Default.Visibility else Icons.Default.VisibilityOff
                                    IconButton(onClick = { passwordVisible2 = !passwordVisible2 }) {
                                        Icon(imageVector = imagen, contentDescription = "Mostrar contraseña")
                                    }
                                },
                                visualTransformation = if (passwordVisible2) VisualTransformation.None else PasswordVisualTransformation(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = {
                                    if (nuevaPassword.length < 6) {
                                        mensajeError = "La contraseña debe tener al menos 6 caracteres."
                                    } else if (nuevaPassword != confirmarPassword) {
                                        mensajeError = "Las contraseñas no coinciden. Revisa bien."
                                    } else {
                                        cargando = true
                                        mensajeError = ""
                                        coroutineScope.launch {
                                            // Mandamos al repositorio el correo, los 8 números y la contraseña final
                                            val exito = authRepository.verificarCodigoYCambiarPassword(email, otp, nuevaPassword)
                                            cargando = false
                                            if (exito) {
                                                // ¡Todo listo! Devolvemos al usuario a la pantalla de Login
                                                onVolver()
                                            } else {
                                                mensajeError = "El código es incorrecto o ya expiró."
                                                // Si el código expira, lo devolvemos al Paso 2 para que lo revise
                                                paso = 2
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                enabled = !cargando
                            ) {
                                if (cargando) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                                else Text("Cambiar Contraseña", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}