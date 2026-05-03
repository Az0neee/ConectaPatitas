package com.example.conectapatitas

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.conectapatitas.data.network.SupabaseClient.supabase
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
import com.example.conectapatitas.ui.screens.PantallaLogin
import com.example.conectapatitas.ui.screens.PantallaPrincipal
import com.example.conectapatitas.ui.screens.PantallaRecuperar
import com.example.conectapatitas.ui.screens.PantallaRegistro
import com.example.conectapatitas.ui.theme.ConectaPatitasTheme
import com.google.firebase.messaging.FirebaseMessaging
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.handleDeeplinks
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pedir permiso de notificaciones (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        supabase.handleDeeplinks(intent)
        enableEdgeToEdge()

        setContent {
            ConectaPatitasTheme {
                val authRepository = remember { SupabaseAuthRepository() }
                val coroutineScope = rememberCoroutineScope()

                var cargandoSesion by remember { mutableStateOf(true) }
                var rutaPantalla by remember { mutableStateOf("login") }

                LaunchedEffect(Unit) {
                    supabase.auth.awaitInitialization()
                    val usuario = authRepository.usuarioActual()

                    if (usuario != null) {
                        rutaPantalla = "principal"

                        // ¡NUEVO!: OBTENER EL TOKEN DE FIREBASE Y GUARDARLO EN SUPABASE
                        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                Log.w("DEBUG_FCM", "Fallo al obtener el token", task.exception)
                                return@addOnCompleteListener
                            }
                            val token = task.result
                            Log.d("DEBUG_FCM", "Token actual: $token")

                            // Guardamos el token en la tabla 'perfiles' de Supabase
                            coroutineScope.launch {
                                try {
                                    val updatePerfil = buildJsonObject { put("fcm_token", token) }
                                    supabase.postgrest.from("perfiles").update(updatePerfil) {
                                        filter { eq("id", usuario.id) }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    } else {
                        rutaPantalla = "login"
                    }
                    cargandoSesion = false
                }

                if (cargandoSesion) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    AnimatedContent(
                        targetState = rutaPantalla,
                        label = "transicion_pantallas",
                        transitionSpec = {
                            fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                        }
                    ) { pantallaActual ->
                        when (pantallaActual) {
                            "login" -> PantallaLogin(
                                onLoginExitoso = { rutaPantalla = "principal" },
                                onIrARegistro = { rutaPantalla = "registro" },
                                onIrARecuperar = { rutaPantalla = "recuperar" }
                            )
                            "registro" -> PantallaRegistro(
                                onRegistroExitoso = { rutaPantalla = "principal" },
                                onVolver = { rutaPantalla = "login" }
                            )
                            "recuperar" -> PantallaRecuperar(onVolver = { rutaPantalla = "login" })
                            "principal" -> PantallaPrincipal(onCerrarSesion = { rutaPantalla = "login" })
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