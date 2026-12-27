package com.example.pilahyuk

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.android.Android

object SupabaseClient {

    private const val SUPABASE_URL =
        "https://smlgbsudwmqwulhcpubj.supabase.co"

    private const val SUPABASE_KEY =
        "sb_publishable_aWgDJf48uuNsdOatWvArRA_E1sUQ6Cq"

    const val REDIRECT_URL =
        "com.example.pilahyuk://login-callback"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Auth) {
            scheme = "com.example.pilahyuk"
            host = "login-callback"
        }

        install(Postgrest)

        httpEngine = Android.create()
    }
}
