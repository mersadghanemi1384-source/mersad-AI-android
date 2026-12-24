package com.mersad.ai

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {
    private lateinit var store: ChatStore
    private lateinit var settingsStore: SettingsStore
    private lateinit var offline: OfflineModel
    private val online = OnlineClient()
    private val messages = mutableListOf<ChatMessage>()
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var sendButton: MaterialButton
    private var busy = false

    private val modelPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) importModel(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ChatStore(this)
        settingsStore = SettingsStore(this)
        offline = OfflineModel(this)
        messages.addAll(store.load())
        buildUi()
        renderMessages()
        refreshStatus()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(0xFF10111A.toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "Mersad AI"
            textSize = 25f
            setTextColor(0xFFF4F2FF.toInt())
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val settings = MaterialButton(this).apply {
            text = "تنظیمات"
            setOnClickListener { showSettings() }
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(settings)
        page.addView(header)

        status = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFFB8B4D2.toInt())
            setPadding(0, dp(2), 0, dp(10))
        }
        page.addView(status)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(14))
        }
        scroll.addView(transcript)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        input = EditText(this).apply {
            hint = "پیامت رو بنویس..."
            textSize = 15f
            setTextColor(0xFFF4F2FF.toInt())
            setHintTextColor(0xFF8C89A4.toInt())
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(0xFF242536.toInt())
            minLines = 1
            maxLines = 4
        }
        sendButton = MaterialButton(this).apply {
            text = "ارسال"
            setOnClickListener { sendMessage() }
        }
        bottom.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(sendButton)
        page.addView(bottom)

        val clear = TextView(this).apply {
            text = "پاک‌کردن گفت‌وگو"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFAAA6C5.toInt())
            setPadding(0, dp(10), 0, dp(4))
            setOnClickListener { confirmClear() }
        }
        page.addView(clear)
        setContentView(page)
    }

    private fun sendMessage() {
        if (busy) return
        val prompt = input.text.toString().trim()
        if (prompt.isEmpty()) return
        input.setText("")
        hideKeyboard()
        messages += ChatMessage(role = "user", text = prompt)
        val assistant = ChatMessage(role = "assistant", text = "در حال فکر کردن…")
        messages += assistant
        store.save(messages)
        renderMessages()
        setBusy(true)

        lifecycleScope.launch {
            try {
                val config = settingsStore.read()
                val answer = when (config.mode) {
                    AiMode.OFFLINE -> {
                        if (!offline.isReady()) error("مدل آفلاین نصب نشده است. از تنظیمات، فایل .litertlm وارد کنید.")
                        if (!offlineReady) offline.load()
                        offline.ask(prompt)
                    }
                    AiMode.ONLINE -> online.ask(config, messages.dropLast(2), prompt)
                    AiMode.AUTO -> {
                        if (offline.isReady()) {
                            try {
                                if (!offlineReady) offline.load()
                                offline.ask(prompt)
                            } catch (e: Exception) {
                                if (config.baseUrl.isNotBlank()) online.ask(config, messages.dropLast(2), prompt)
                                else throw e
                            }
                        } else if (config.baseUrl.isNotBlank()) {
                            online.ask(config, messages.dropLast(2), prompt)
                        } else error("برای شروع، در تنظیمات یک مدل آفلاین وارد کنید یا سرویس آنلاین را تنظیم کنید.")
                    }
                }
                replaceLastAssistant(answer)
            } catch (e: Exception) {
                replaceLastAssistant("نتونستم پاسخ بدم: ${e.message ?: "خطای نامشخص"}")
            } finally {
                setBusy(false)
            }
        }
    }

    private var offlineReady = false

    private fun replaceLastAssistant(text: String) {
        val index = messages.indexOfLast { it.role == "assistant" }
        if (index >= 0) messages[index] = messages[index].copy(text = text)
        store.save(messages)
        renderMessages()
    }

    private fun renderMessages() {
        transcript.removeAllViews()
        if (messages.isEmpty()) {
            val welcome = TextView(this).apply {
                text = "سلام! من مرصاد AI هستم.\n\nبرای شروع، از تنظیمات مدل آفلاین یا سرویس آنلاین را پیکربندی کن."
                textSize = 17f
                setTextColor(0xFFE5E1FF.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(48), dp(20), dp(48))
            }
            transcript.addView(welcome)
        }
        messages.forEach { message ->
            val card = TextView(this).apply {
                text = (if (message.role == "user") "شما\n" else "Mersad AI\n") + message.text
                textSize = 15f
                setTextColor(if (message.role == "user") 0xFFFFFFFF.toInt() else 0xFFECEAFF.toInt())
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(if (message.role == "user") 0xFF393253.toInt() else 0xFF222433.toInt())
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            }
            val lp = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
                if (message.role == "user") leftMargin = dp(34) else rightMargin = dp(20)
            }
            transcript.addView(card, lp)
        }
    }

    private fun setBusy(value: Boolean) {
        busy = value
        sendButton.isEnabled = !value
        sendButton.text = if (value) "..." else "ارسال"
    }

    private fun refreshStatus() {
        val s = settingsStore.read()
        val local = if (offline.isReady()) "مدل آفلاین: آماده" else "مدل آفلاین: وارد نشده"
        status.text = "$local  •  حالت: ${s.mode.name}"
    }

    private fun showSettings() {
        val current = settingsStore.read()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val mode = Spinner(this)
        mode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("خودکار (آفلاین سپس آنلاین)", "فقط آفلاین", "فقط آنلاین"))
        mode.setSelection(when (current.mode) { AiMode.AUTO -> 0; AiMode.OFFLINE -> 1; AiMode.ONLINE -> 2 })
        val base = field("آدرس پایه API (مثلاً https://host/v1)", current.baseUrl)
        val model = field("نام مدل آنلاین (مثلاً model-name)", current.modelName)
        val key = field("کلید API (اختیاری)", current.apiKey, password = true)
        container.addView(label("حالت اجرا")); container.addView(mode)
        container.addView(label("سرویس آنلاین سازگار با OpenAI")); container.addView(base)
        container.addView(model); container.addView(key)
        MaterialAlertDialogBuilder(this)
            .setTitle("تنظیمات Mersad AI")
            .setView(container)
            .setNeutralButton("واردکردن مدل آفلاین") { _, _ -> modelPicker.launch(arrayOf("*/*")) }
            .setNegativeButton("بستن", null)
            .setPositiveButton("ذخیره") { _, _ ->
                val selected = when (mode.selectedItemPosition) { 1 -> AiMode.OFFLINE; 2 -> AiMode.ONLINE; else -> AiMode.AUTO }
                settingsStore.write(AiSettings(selected, base.text.toString(), key.text.toString(), model.text.toString()))
                refreshStatus()
            }.show()
    }

    private fun field(hintText: String, value: String, password: Boolean = false): EditText =
        EditText(this).apply {
            hint = hintText
            setText(value)
            textSize = 14f
            if (password) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        setTextColor(0xFFDDD9F4.toInt())
        textSize = 13f
        setPadding(0, dp(8), 0, 0)
    }

    private fun importModel(uri: Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(offline.modelFile()).use { output -> input.copyTo(output) }
            } ?: error("فایل قابل خواندن نیست.")
            offline.close()
            offlineReady = false
            refreshStatus()
            Toast.makeText(this, "فایل مدل وارد شد. بارگذاری آن هنگام اولین پیام انجام می‌شود.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "خطا در واردکردن مدل: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle("پاک‌کردن گفت‌وگو")
            .setMessage("تمام پیام‌های ذخیره‌شده این گفت‌وگو پاک شوند؟")
            .setNegativeButton("انصراف", null)
            .setPositiveButton("پاک کن") { _, _ ->
                messages.clear(); store.clear(); renderMessages()
            }.show()
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(input.windowToken, 0)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        offline.close()
        super.onDestroy()
    }
}
