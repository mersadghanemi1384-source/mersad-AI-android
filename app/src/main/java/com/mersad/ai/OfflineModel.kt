package com.mersad.ai

import android.content.Context
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Runs a user-imported LiteRT-LM .litertlm model fully on-device.
 * The model is not bundled because model files are large and device-dependent.
 */
class OfflineModel(private val context: Context) {
    private var engine: Engine? = null

    fun modelFile(): File = File(context.filesDir, "assistant.litertlm")
    fun isReady(): Boolean = modelFile().exists() && modelFile().length() > 0L

    suspend fun load() = withContext(Dispatchers.IO) {
        check(isReady()) { "ابتدا یک فایل مدل سازگار با پسوند .litertlm وارد کنید." }
        engine?.close()
        val instance = Engine(EngineConfig(modelPath = modelFile().absolutePath))
        instance.initialize()
        engine = instance
    }

    suspend fun ask(prompt: String): String = withContext(Dispatchers.IO) {
        val active = engine ?: error("مدل آفلاین هنوز بارگذاری نشده است.")
        active.createConversation().use { conversation ->
            conversation.sendMessage(prompt).toString()
        }
    }

    fun close() {
        engine?.close()
        engine = null
    }
}
