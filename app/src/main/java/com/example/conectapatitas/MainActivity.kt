package com.example.conectapatitas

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
// IMPORTACIONES NUEVAS PARA ESPERAR A SUPABASE
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import io.github.jan.supabase.gotrue.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ConectaPatitasTheme {
                val authRepository = remember { SupabaseAuthRepository() }

                // Nuevo estado: pantalla de carga mientras verificamos la sesión
                var cargandoSesion by remember { mutableStateOf(true) }
                var rutaPantalla by remember { mutableStateOf("login") }

                // Efecto que se ejecuta apenas arranca la app
                LaunchedEffect(Unit) {
                    // Magia: Esperamos a que Supabase lea la memoria del celular
                    supabase.auth.awaitInitialization()

                    // Ahora sí verificamos de forma segura
                    rutaPantalla = if (authRepository.usuarioActual() != null) "principal" else "login"
                    cargandoSesion = false
                }

                if (cargandoSesion) {
                    // Ruedita de carga rápida al abrir la app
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
}