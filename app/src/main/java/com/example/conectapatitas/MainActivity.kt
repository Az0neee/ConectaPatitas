package com.example.conectapatitas

import android.content.Intent // ¡IMPORTACIÓN NECESARIA!
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.conectapatitas.ui.theme.ConectaPatitasTheme
import com.example.conectapatitas.ui.screens.PantallaPrincipal
import com.example.conectapatitas.ui.screens.PantallaLogin
import com.example.conectapatitas.ui.screens.PantallaRegistro
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
// IMPORTACIONES DE SUPABASE
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.handleDeeplinks // ¡IMPORTACIÓN NECESARIA!

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. ¡NUEVO! Atrapa el enlace secreto si la app estaba cerrada por completo
        supabase.handleDeeplinks(intent)

        enableEdgeToEdge()

        setContent {
            ConectaPatitasTheme {
                val authRepository = remember { SupabaseAuthRepository() }

                // Nuevo estado: pantalla de carga mientras verificamos la sesión
                var cargandoSesion by remember { mutableStateOf(true) }
                var rutaPantalla by remember { mutableStateOf("login") }

                // Efecto que se ejecuta apenas arranca la app
                LaunchedEffect(Unit) {
                    // Magia: Esperamos a que Supabase lea la memoria del celular o el Deep Link
                    supabase.auth.awaitInitialization()

                    // Ahora sí verificamos de forma segura si ya hay un usuario logueado
                    rutaPantalla = if (authRepository.usuarioActual() != null) "principal" else "login"
                    cargandoSesion = false
                }

                if (cargandoSesion) {
                    // Ruedita de carga rápida al abrir la app o al regresar de Google
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    when (rutaPantalla) {
                        "login" -> {
                            PantallaLogin(
                                onLoginExitoso = { rutaPantalla = "principal" },
                                onIrARegistro = { rutaPantalla = "registro" }
                            )
                        }
                        "registro" -> {
                            PantallaRegistro(
                                onRegistroExitoso = { rutaPantalla = "principal" },
                                onVolver = { rutaPantalla = "login" }
                            )
                        }
                        "principal" -> {
                            PantallaPrincipal(
                                onCerrarSesion = { rutaPantalla = "login" }
                            )
                        }
                    }
                }
            }
        }
    }

    // 2. ¡NUEVO! Atrapa el enlace si el navegador devuelve la app y esta estaba minimizada
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pasamos el nuevo intent a Supabase para que extraiga el token de Google
        supabase.handleDeeplinks(intent)
    }
}