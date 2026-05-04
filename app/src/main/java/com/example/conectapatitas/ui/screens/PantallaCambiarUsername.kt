package com.example.conectapatitas.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import com.example.conectapatitas.data.repository.SupabaseAuthRepository
import kotlinx.coroutines.launch
import java.util.*
import java.text.SimpleDateFormat

@Composable
fun PantallaCambiarUsername(
    usernameActual: String,
    authRepository: SupabaseAuthRepository,
    onVolver: () -> Unit,
    onUsernameCambiado: (String) -> Unit
) {
    var baseUsername by remember { mutableStateOf("") }
    var hashtag by remember { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var puedeCambiar by remember { mutableStateOf(true) }
    var diasRestantes by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val partesActual = usernameActual.split("#")
    val usernameBaseActual = partesActual.getOrNull(0) ?: ""

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val datos = authRepository.obtenerDatosUsuario()
                val ultimoCambio = datos?.get("username_ultimo_cambio") as? String
                if (ultimoCambio != null) {
                    try {
                        val formato = SimpleDateFormat("yyyy-MM-dd")
                        val fechaUltimo = formato.parse(ultimoCambio)
                        if (fechaUltimo != null) {
                            val calUltimo = Calendar.getInstance().apply { time = fechaUltimo }
                            val calAhora = Calendar.getInstance()
                            calUltimo.add(Calendar.MONTH, 1)
                            if (calUltimo.after(calAhora)) {
                                puedeCambiar = false
                                val diff = calUltimo.timeInMillis - calAhora.timeInMillis
                                diasRestantes = (diff / (1000 * 60 * 60 * 24)).toInt() + 1
                            }
                        }
                    } catch (e: Exception) { }
                }
            } catch (e: Exception) { }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Cambiar nombre de usuario", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Username actual: @$usernameActual", style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(24.dp))

        if (!puedeCambiar) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("No puedes cambiar tu username aún", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text("Podrás cambiarlo en $diasRestantes días", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onVolver) { Text("Volver") }
        } else {
            Text("Elige tu nuevo username:", style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = baseUsername,
                onValueChange = { baseUsername = it.filter { c -> c.isLetterOrDigit() }.take(20) },
                label = { Text("Nombre de usuario") },
                placeholder = { Text("Ej: juan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = hashtag,
                    onValueChange = { hashtag = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Código (opcional)") },
                    placeholder = { Text("123456") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Deja el código vacío para generar uno aleatorio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(16.dp))

            if (baseUsername.isNotEmpty()) {
                val preview = if (hashtag.isNotEmpty()) "${baseUsername}#$hashtag" else "${baseUsername}#------"
                Text("Vista previa: @$preview", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
            }

            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (baseUsername.isEmpty()) {
                        error = "Ingresa un nombre de usuario"
                        return@Button
                    }
                    guardando = true
                    error = null
                    coroutineScope.launch {
                        try {
                            val usernameFinal = if (hashtag.isNotEmpty()) "${baseUsername}#$hashtag" else baseUsername
                            val resultado = authRepository.cambiarUsername(usernameFinal)
                            if (resultado) {
                                onUsernameCambiado(usernameFinal)
                            } else {
                                error = "Ese username ya existe o no se pudo cambiar (espera 30 días)"
                            }
                        } catch (e: Exception) {
                            error = "Error: ${e.message}"
                        } finally {
                            guardando = false
                        }
                    }
                },
                enabled = !guardando && baseUsername.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (guardando) "Guardando..." else "Confirmar cambio", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onVolver) { Text("Volver", color = MaterialTheme.colorScheme.primary) }
        }
    }
}
