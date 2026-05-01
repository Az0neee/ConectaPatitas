package com.example.conectapatitas.data.network

import com.example.conectapatitas.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.googleNativeLogin

object SupabaseClient {
    val supabase = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        // Configuramos Auth para que sepa recibir el regreso de Google
        install(Auth) {
            scheme = "conectapatitas"
            host = "login"
        }

        install(Postgrest)
        install(Storage)
        install(Realtime)

        install(ComposeAuth) {
            googleNativeLogin(
                serverClientId = "176664243372-p4opin8qn2g9tr8ojtvoi47kfnftmd6k.apps.googleusercontent.com"
            )
        }
    }
}