package com.huly.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Both values are meant to be public: what a request may touch is decided by Row Level Security
 * on the server. The secret and service_role keys must never appear in the app.
 */
internal object SupabaseConfig {
    const val URL = "https://psnnrxtmeufstwbazyvm.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_WLcyXU3CMPUoCzbo-7H1vw_hqgwKxql"
}

internal class Reply(val status: Int, val body: String) {
    val ok: Boolean get() = status in 200..299
    fun json(): JsonElement? = runCatching { Json.parseToJsonElement(body) }.getOrNull()
}

@Singleton
class SupabaseApi @Inject constructor() {
    private val client = HttpClient(Android) {
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
        }
    }

    internal suspend fun send(
        method: HttpMethod,
        path: String,
        body: String? = null,
        token: String? = null,
        representation: Boolean = false,
    ): Reply {
        val response = client.request(SupabaseConfig.URL + path) {
            this.method = method
            header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            if (token != null) header("Authorization", "Bearer $token")
            if (representation) header("Prefer", "return=representation")
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
        return Reply(response.status.value, response.bodyAsText())
    }
}
