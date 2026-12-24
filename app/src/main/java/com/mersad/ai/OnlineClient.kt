package com.mersad.ai

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OnlineClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun ask(settings: AiSettings, history: List<ChatMessage>, prompt: String): String =
        withContext(Dispatchers.IO) {
            require(settings.baseUrl.isNotBlank()) { "آدرس سرویس آنلاین را در تنظیمات وارد کنید." }
            require(settings.modelName.isNotBlank()) { "نام مدل آنلاین را در تنظیمات وارد کنید." }

            val messages = JSONArray()
            history.takeLast(20).forEach { m ->
                if (m.role == "user" || m.role == "assistant") {
                    messages.put(JSONObject().put("role", m.role).put("content", m.text))
                }
            }
            messages.put(JSONObject().put("role", "user").put("content", prompt))

            val body = JSONObject()
                .put("model", settings.modelName)
                .put("messages", messages)
                .put("stream", false)
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val url = settings.baseUrl.trim().trimEnd('/') +
                if (settings.baseUrl.trim().endsWith("/chat/completions")) "" else "/chat/completions"

            val builder = Request.Builder().url(url).post(body)
                .header("Content-Type", "application/json")
            if (settings.apiKey.isNotBlank()) builder.header("Authorization", "Bearer ${settings.apiKey}")

            client.newCall(builder.build()).execute().use { response ->
                val responseText = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("خطای سرویس (${response.code}): ${responseText.take(500)}")
                val json = JsonParser.parseString(responseText).asJsonObject
                json.getAsJsonArray("choices")
                    ?.get(0)?.asJsonObject
                    ?.getAsJsonObject("message")
                    ?.get("content")?.asString
                    ?: "پاسخ معتبری از سرویس دریافت نشد."
            }
        }
}
