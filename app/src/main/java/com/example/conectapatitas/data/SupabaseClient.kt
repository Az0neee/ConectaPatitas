package com.example.conectapatitas.data.network // Cambia esto si tu estructura de carpetas es distinta

import com.example.conectapatitas.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseClient {
    // Inicializamos el cliente usando las credenciales seguras de tu BuildConfig
    val supabase = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        // Aquí le decimos a Supabase qué "poderes" (módulos) vamos a usar en la app
        install(Auth)      // Para el login y registro
        install(Postgrest) // Para leer y escribir en las tablas de la base de datos
        install(Storage)   // Para subir y descargar fotos de las mascotas
        install(Realtime)  // Para los chats en vivo
    }
}