package com.mersad.ai

import android.content.Context

enum class AiMode { AUTO, OFFLINE, ONLINE }

data class AiSettings(
    val mode: AiMode = AiMode.AUTO,
    val baseUrl: String = "",
    val apiKey: String = "",
    val modelName: String = ""
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("mersad_settings", Context.MODE_PRIVATE)

    fun read() = AiSettings(
        mode = runCatching { AiMode.valueOf(prefs.getString("mode", "AUTO")!!) }.getOrDefault(AiMode.AUTO),
        baseUrl = prefs.getString("base_url", "") ?: "",
        apiKey = prefs.getString("api_key", "") ?: "",
        modelName = prefs.getString("model_name", "") ?: ""
    )

    fun write(settings: AiSettings) {
        prefs.edit()
            .putString("mode", settings.mode.name)
            .putString("base_url", settings.baseUrl.trim())
            .putString("api_key", settings.apiKey)
            .putString("model_name", settings.modelName.trim())
            .apply()
    }
}
