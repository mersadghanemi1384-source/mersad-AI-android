package com.mersad.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ChatStore(context: Context) {
    private val prefs = context.getSharedPreferences("mersad_chat", Context.MODE_PRIVATE)

    fun load(): MutableList<ChatMessage> {
        val raw = prefs.getString("messages", "[]") ?: "[]"
        val result = mutableListOf<ChatMessage>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result += ChatMessage(
                    id = o.optLong("id"),
                    role = o.optString("role"),
                    text = o.optString("text"),
                    createdAt = o.optLong("createdAt")
                )
            }
        } catch (_: Exception) { }
        return result
    }

    fun save(messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.takeLast(250).forEach {
            arr.put(JSONObject().apply {
                put("id", it.id); put("role", it.role)
                put("text", it.text); put("createdAt", it.createdAt)
            })
        }
        prefs.edit().putString("messages", arr.toString()).apply()
    }

    fun clear() { prefs.edit().remove("messages").apply() }
}
