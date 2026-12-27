package com.rizz.ujianai

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object LlmClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    var endpoint = "https://api.groq.com/openai/v1/chat/completions"
    var apiKey = BuildConfig.GROQ_API_KEY
    var model = "llama-3.1-8b-instant"

    fun ask(soal: String): String {
        val system = "Kamu asisten ujian. Baca soal pilihan ganda dari teks layar. " +
                "Balas singkat: huruf jawaban + alasan 1 kalimat."
        val body = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", system))
                put(JSONObject().put("role", "user").put("content", soal))
            })
            put("temperature", 0.2)
            put("max_tokens", 300)
        }
        val req = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return try {
            client.newCall(req).execute().use { r ->
                val raw = r.body?.string() ?: return "empty"
                if (!r.isSuccessful) return "HTTP ${r.code}: ${raw.take(200)}"
                JSONObject(raw)
                    .optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content")
                    ?: raw
            }
        } catch (e: Exception) {
            "[error] ${e.message}"
        }
    }
}
