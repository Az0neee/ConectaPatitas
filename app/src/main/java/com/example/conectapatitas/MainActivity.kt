package com.example.conectapatitas

import android.content.Intent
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
// ¡NUEVA IMPORTACIÓN AGREGADA!
import com.example.conectapatitas.ui.screens.PantallaRecuperar
import com.example.conectapatitas.data.repository.SupabaseAuthRepository

import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.handleDeeplinks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supabase.handleDeeplinks(intent)
        enableEdgeToEdge()

        setContent {
            ConectaPatitasTheme {
                val authRepository = remember { SupabaseAuthRepository() }

                var cargandoSesion by remember { mutableStateOf(true) }
                var rutaPantalla by remember { mutableStateOf("login") }

                LaunchedEffect(Unit) {
                    supabase.auth.awaitInitialization()
                    rutaPantalla = if (authRepository.usuarioActual() != null) "principal" else "login"
                    cargandoSesion = false
                }

                if (cargandoSesion) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    // --- ANIMACIÓN DE DIFUMINACIÓN (ESTILO CROSSFADE RÁPIDO) ---
                    AnimatedContent(
                        targetState = rutaPantalla,
                        label = "transicion_pantallas",
                        transitionSpec = {
                            fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                        }
                    ) { pantallaActual ->
                        when (pantallaActual) {
                            "login" -> {
                                PantallaLogin(
                                    onLoginExitoso = { rutaPantalla = "principal" },
                                    onIrARegistro = { rutaPantalla = "registro" },
                                    onIrARecuperar = { rutaPantalla = "recuperar" }
                                )
                            }
                            "registro" -> {
                                PantallaRegistro(
                                    onRegistroExitoso = { rutaPantalla = "principal" },
                                    onVolver = { rutaPantalla = "login" }
                                )
                            }
                            // --- PANTALLA DE RECUPERACIÓN CONECTADA ---
                            "recuperar" -> {
                                PantallaRecuperar(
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        supabase.handleDeeplinks(intent)
    }
}