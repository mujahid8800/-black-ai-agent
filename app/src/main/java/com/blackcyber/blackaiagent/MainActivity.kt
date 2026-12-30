package com.blackcyber.blackaiagent

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(6, 13, 18)
    private val panel = Color.rgb(14, 29, 35)
    private val cyan = Color.rgb(45, 225, 208)
    private val white = Color.rgb(238, 247, 247)
    private val muted = Color.rgb(151, 177, 181)
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var femaleVoice = true
    private val prefs by lazy { getSharedPreferences("black_agent_memory", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        setContentView(buildScreen())
        restoreTranscript()
        addMessage("BLACK AI", "আসসালামু আলাইকুম! আমি BLACK AI AGENT-এর প্রাথমিক সহকারী। ভয়েস ইনপুট, কথা শোনানো এবং লোকাল মেমোরি চালু আছে।")
    }

    private fun buildScreen(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(18), dp(20), dp(18), dp(18))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        content.addView(TextView(this).apply {
            text = "◈  BLACK AI AGENT"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }, match())
        content.addView(label("YOUR PERSONAL ANDROID ASSISTANT"), match())
        content.addView(TextView(this).apply {
            text = "◉"
            textSize = 88f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(0, dp(12), 0, dp(2))
        }, match())
        status = label("●  READY • LOCAL MODE")
        status.setTextColor(cyan)
        content.addView(status, match())

        val voiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        voiceRow.addView(actionButton("🎙 কথা বলুন") { startListening() }, weight())
        voiceRow.addView(actionButton(if (femaleVoice) "♀ Female" else "♂ Male") {
            femaleVoice = !femaleVoice
            toast(if (femaleVoice) "Female voice preference selected" else "Male voice preference selected")
        }, weight())
        content.addView(voiceRow, match())

        content.addView(sectionTitle("TRANSCRIPT"))
        transcript = TextView(this).apply {
            textSize = 14f
            setTextColor(white)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setLineSpacing(dp(3).toFloat(), 1f)
            background = rounded(panel, Color.rgb(38, 83, 88))
            minHeight = dp(160)
        }
        content.addView(transcript, match())
        input = EditText(this).apply {
            hint = "বাংলায় লিখুন বা মাইক্রোফোন চাপুন..."
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, Color.rgb(38, 83, 88))
        }
        content.addView(input, match().apply { topMargin = dp(12) })
        content.addView(actionButton("➤  SEND MESSAGE") { sendTypedMessage() }, match())

        content.addView(sectionTitle("AGENT TOOLS"))
        val tools = listOf(
            "MEMORY" to { showMemory() },
            "LIVE CAMERA" to { openCamera() },
            "SCREEN SHARE" to { requestScreenShare() },
            "OPEN SETTINGS" to { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) },
            "CLEAR CHAT" to { clearMemory() }
        )
        tools.forEach { (name, action) -> content.addView(actionButton("◇  $name", action), match()) }
        content.addView(label("Privacy: camera and screen capture start only after your action and Android permission."))
        content.addView(label("AI cloud connection is not configured yet. This build uses local commands and device speech services."))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return page
    }

    private fun sendTypedMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        handleMessage(message)
    }

    private fun handleMessage(message: String) {
        addMessage("আপনি", message)
        val lower = message.lowercase(Locale.ROOT)
        val reply = when {
            lower.contains("সময়") || lower.contains("time") ->
                "এখন সময় ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())}।"
            lower.contains("ক্যামেরা") || lower.contains("camera") -> {
                openCamera()
                "ক্যামেরা খোলার অনুরোধ পাঠিয়েছি।"
            }
            lower.contains("সেটিং") || lower.contains("settings") -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                "ফোনের Settings খুলছি।"
            }
            lower.contains("মনে রাখ") -> {
                prefs.edit().putString("user_note", message).apply()
                "আপনার কথাটি এই ফোনে লোকালি সংরক্ষণ করেছি।"
            }
            lower.contains("মেমোরি") || lower.contains("memory") ->
                "লোকাল মেমোরি: " + (prefs.getString("user_note", "এখনো কোনো নোট সংরক্ষিত নেই।") ?: "খালি")
            lower.contains("হ্যালো") || lower.contains("আসসালামু") || lower.contains("hello") ->
                "ওয়ালাইকুম আসসালাম! কীভাবে সাহায্য করতে পারি?"
            else ->
                "আপনার কথা পেয়েছি: “$message”। এই সংস্করণে অফলাইন কমান্ড ও লোকাল মেমোরি কাজ করে। পূর্ণ AI উত্তর পেতে পরবর্তী ধাপে নিরাপদ AI সার্ভিস সংযোগ করতে হবে।"
        }
        addMessage("BLACK AI", reply)
        speak(reply)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("এই ফোনে Speech Recognition সার্ভিস পাওয়া যায়নি।")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        try {
            speech?.destroy()
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "●  শুনছি..." }
                override fun onBeginningOfSpeech() { status.text = "●  বলুন..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "●  ভাবছি..." }
                override fun onError(error: Int) {
                    status.text = "●  READY"
                    toast("কথা বোঝা যায়নি। আবার চেষ্টা করুন।")
                }
                override fun onResults(results: Bundle?) {
                    status.text = "●  READY"
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) handleMessage(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            speech?.startListening(intent)
        } catch (e: Exception) {
            status.text = "●  READY"
            toast("মাইক্রোফোন চালু করা যায়নি: ${e.message}")
        }
    }

    private fun openCamera() {
        try {
            val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
            if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            else toast("ক্যামেরা অ্যাপ পাওয়া যায়নি।")
        } catch (_: Exception) { toast("ক্যামেরা খোলা যায়নি।") }
    }

    private fun requestScreenShare() {
        try {
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(manager.createScreenCaptureIntent(), 72)
        } catch (_: Exception) { toast("স্ক্রিন শেয়ার এই ডিভাইসে চালু করা যায়নি।") }
    }

    @Deprecated("Android callback for MediaProjection consent")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 72) {
            if (resultCode == RESULT_OK && data != null) {
                toast("স্ক্রিন ক্যাপচারের অনুমতি পাওয়া গেছে। স্ক্রিন বিশ্লেষণ পরবর্তী সংস্করণে যুক্ত হবে।")
            } else toast("স্ক্রিন শেয়ার বাতিল হয়েছে।")
        }
    }

    private fun showMemory() {
        val note = prefs.getString("user_note", "কোনো নোট সংরক্ষিত নেই।")
        val count = prefs.getInt("message_count", 0)
        addMessage("MEMORY", "সংরক্ষিত নোট: $note\nএই সেশনে বার্তা: $count")
    }

    private fun clearMemory() {
        prefs.edit().remove("user_note").remove("transcript").putInt("message_count", 0).apply()
        transcript.text = ""
        addMessage("BLACK AI", "চ্যাট ও লোকাল নোট মুছে দেওয়া হয়েছে।")
    }

    private fun addMessage(sender: String, message: String) {
        val line = "$sender: $message"
        transcript.append((if (transcript.text.isNotEmpty()) "\n\n" else "") + line)
        prefs.edit().putString("transcript", transcript.text.toString().takeLast(6000))
            .putInt("message_count", prefs.getInt("message_count", 0) + 1).apply()
    }

    private fun restoreTranscript() {
        val saved = prefs.getString("transcript", null)
        if (!saved.isNullOrBlank()) transcript.text = saved
    }

    private fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "black-agent-${System.currentTimeMillis()}")
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS
        if (ttsReady) {
            val languageResult = tts?.setLanguage(Locale("bn", "BD")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale("bn")
            }
            tts?.setSpeechRate(0.92f)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else if (requestCode == 41) toast("ভয়েস ব্যবহারের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।")
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        letterSpacing = 0.14f
        setTextColor(cyan)
        setPadding(2, dp(18), 2, dp(8))
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(muted)
        setPadding(0, dp(7), 0, dp(7))
    }

    private fun actionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 13f
        isAllCaps = false
        setTextColor(white)
        background = rounded(panel, Color.rgb(38, 112, 112))
        setPadding(dp(8), dp(8), dp(8), dp(8))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
    }

    private fun rounded(color: Int, stroke: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        setStroke(dp(1), stroke)
        cornerRadius = dp(14).toFloat()
    }
    private fun match() = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun weight() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        speech?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
