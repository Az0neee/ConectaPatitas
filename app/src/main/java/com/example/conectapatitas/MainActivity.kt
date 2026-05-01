package com.example.conectapatitas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.conectapatitas.ui.theme.ConectaPatitasTheme
import com.example.conectapatitas.ui.screens.PantallaPrincipal
import com.example.conectapatitas.ui.screens.PantallaLogin
import com.example.conectapatitas.ui.screens.PantallaRegistro
import com.example.conectapatitas.data.repository.AuthRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ConectaPatitasTheme {
                // Quitamos el Scaffold y el Box que estaban sobrando aquí
                val authRepository = remember { AuthRepository() }

                var rutaPantalla by remember {
                    mutableStateOf(if (authRepository.usuarioActual() != null) "principal" else "login")
                }

                // El enrutador maneja las pantallas directamente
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