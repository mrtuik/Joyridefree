package inc.`fun`.joyride.free

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.InputType
import android.view.WindowInsets
import android.widget.*
import inc.`fun`.joyride.skydive.SkydiveWindows

/** Start screen of the free mode. No ChatGPT account and no paid plan. */
class FreeActivity : Activity() {
    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-flash"
        private const val VOICE = 1
    }

    private val prefs by lazy { getSharedPreferences("free", MODE_PRIVATE) }
    private val languages = listOf("bn-IN", "en-IN", "hi-IN")
    private lateinit var key: EditText
    private lateinit var model: EditText
    private lateinit var language: Spinner
    private lateinit var task: EditText
    private lateinit var info: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        fun text(value: String, size: Float = 15f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, 16, 0, 16)
            page.addView(this)
        }
        fun field(label: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
            hint = label
            inputType = type
            page.addView(this)
        }
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
            page.addView(this)
        }
        text("Joyride Free", 28f)
        text("Runs on your own free Gemini API key. Your screen and requests are sent to Google; " +
            "on the free tier Google may use them to improve its products.")
        key = field("Gemini API key", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        button("Get a free key") { open(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) }
        model = field("Model")
        language = Spinner(this)
        language.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, languages)
        page.addView(language)
        button("1. Enable app access") { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        text("Blocked? App info → ⋮ → Allow restricted settings, then try again.", 13f)
        task = field("What should I do?", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        button("🎤 Speak") { listen() }
        button("▶ Start") { start() }
        info = text("")

        key.setText(prefs.getString("key", ""))
        model.setText(prefs.getString("model", DEFAULT_MODEL))
        language.setSelection(languages.indexOf(prefs.getString("language", "bn-IN")).coerceAtLeast(0))

        val scroll = ScrollView(this).apply { addView(page) }
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        setContentView(scroll)
        if (state == null && intent.getBooleanExtra("listen", false)) listen()
    }

    override fun onResume() {
        super.onResume()
        val last = prefs.getString("last", "").orEmpty()
        info.text = if (SkydiveWindows.instance == null) "App access: OFF"
            else "App access: ON" + if (last.isEmpty()) "" else "\nLast: $last"
    }

    private fun save() {
        prefs.edit()
            .putString("key", key.text.toString().trim())
            .putString("model", model.text.toString().trim())
            .putString("language", languages[language.selectedItemPosition])
            .apply()
    }

    override fun onPause() {
        save()
        super.onPause()
    }

    private fun open(intent: Intent) {
        try { startActivity(intent) }
        catch (_: ActivityNotFoundException) { toast("No app can open this") }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languages[language.selectedItemPosition])
        try { startActivityForResult(intent, VOICE) }
        catch (_: ActivityNotFoundException) { toast("Voice input is not available on this phone") }
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        if (code != VOICE || result != RESULT_OK) return
        val said = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
        task.setText(said)
        start()
    }

    private fun start() {
        save()
        val service = SkydiveWindows.instance
        when {
            key.text.isBlank() -> toast("Paste your Gemini API key first")
            service == null -> toast("Enable app access first")
            task.text.isBlank() -> toast("Tell me what to do")
            else -> {
                FreeAgent.start(service, task.text.toString().trim())
                task.setText("")
                moveTaskToBack(true)
            }
        }
    }
}
