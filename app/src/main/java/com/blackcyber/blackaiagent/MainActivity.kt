package com.blackcyber.blackaiagent

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(5, 11, 16)
    private val panel = Color.rgb(13, 28, 34)
    private val cyan = Color.rgb(54, 231, 214)
    private val white = Color.rgb(239, 247, 247)
    private val muted = Color.rgb(151, 177, 181)
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val prefs by lazy { getSharedPreferences("black_agent_memory", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        setContentView(buildScreen())
        restoreTranscript()
        if (transcript.text.isEmpty()) {
            addMessage("BLACK AI", "আসসালামু আলাইকুম! আমি BLACK AI AGENT। ভয়েস, লোকাল মেমোরি এবং ফোনের কিছু অনুমোদিত কাজ করতে পারি।")
        }
    }

    private fun buildScreen(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(16), dp(16), dp(16), dp(16))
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
        val orb = OrbView()
        content.addView(orb, LinearLayout.LayoutParams(dp(230), dp(205)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(4)
            bottomMargin = dp(2)
        })
        orb.playIntro()
        status = label("●  READY • ASSISTANT MODE")
        status.setTextColor(cyan)
        content.addView(status, match())

        val liveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        liveRow.addView(actionButton("▣  LIVE CAMERA") { openCamera() }, weight())
        liveRow.addView(actionButton("▤  SHARE SCREEN") { requestScreenShare() }, weight())
        content.addView(liveRow, match())

        val digitalPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = rounded(Color.rgb(9, 24, 31), Color.rgb(39, 116, 119))
        }
        digitalPanel.addView(AvatarView(), LinearLayout.LayoutParams(dp(132), dp(158)))
        val controlColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        controlColumn.addView(sectionTitle("DIGITAL AGENT CORE"))
        controlColumn.addView(actionButton("▣  CHAT") { input.requestFocus() })
        controlColumn.addView(actionButton("⚙  AI CONNECTION") { showAiSettings() })
        digitalPanel.addView(controlColumn, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(digitalPanel, match().apply { topMargin = dp(12) })

        val voiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        voiceRow.addView(actionButton("🎙  কথা বলুন") { startListening() }, weight())
        voiceRow.addView(actionButton("⚙  AI সেটিং (ঐচ্ছিক)") { showAiSettings() }, weight())
        content.addView(voiceRow, match())

        content.addView(sectionTitle("TRANSCRIPT"))
        transcript = TextView(this).apply {
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f)
            includeFontPadding = false
            setTextColor(white)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setLineSpacing(dp(3).toFloat(), 1f)
            background = rounded(panel, Color.rgb(38, 83, 88))
            minHeight = dp(150)
        }
        content.addView(transcript, match())
        input = EditText(this).apply {
            hint = "বাংলায় লিখুন বা মাইক্রোফোন চাপুন..."
            setHintTextColor(muted)
            setTextColor(white)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel, Color.rgb(38, 83, 88))
        }
        content.addView(input, match().apply { topMargin = dp(12) })
        content.addView(actionButton("➤  SEND MESSAGE") { sendTypedMessage() }, match())

        content.addView(label("সাধারণ কমান্ড API ছাড়াই চলে। অনলাইন AI চালাতে AI Connection-এ নিজের API key দিন।"))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return page
    }

    // Modest, fully clothed holographic assistant avatar.
    private inner class AvatarView : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var pulse = 0f
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val unit = minOf(width, height) / 150f
            pulse = (pulse + 2f) % 360f
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(cx, cy, 72f * unit,
                intArrayOf(0x5535E7D6, 0x2221A8B8, Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, 72f * unit, p)
            p.shader = null
            p.color = 0xFF12394A.toInt()
            canvas.drawRoundRect(cx - 48f*unit, cy + 18f*unit, cx + 48f*unit, cy + 72f*unit, 20f*unit, 20f*unit, p)
            p.color = 0xFF1A6270.toInt()
            val suit = Path().apply {
                moveTo(cx - 28f*unit, cy + 18f*unit)
                lineTo(cx - 20f*unit, cy + 2f*unit)
                lineTo(cx + 20f*unit, cy + 2f*unit)
                lineTo(cx + 28f*unit, cy + 18f*unit)
                lineTo(cx + 40f*unit, cy + 70f*unit)
                lineTo(cx - 40f*unit, cy + 70f*unit)
                close()
            }
            canvas.drawPath(suit, p)
            p.color = 0xFF9AF8EF.toInt()
            canvas.drawRoundRect(cx - 15f*unit, cy + 2f*unit, cx + 15f*unit, cy + 27f*unit, 7f*unit, 7f*unit, p)
            p.color = 0xFF4A9EAD.toInt()
            canvas.drawRoundRect(cx - 12f*unit, cy - 18f*unit, cx + 12f*unit, cy + 16f*unit, 8f*unit, 8f*unit, p)
            p.shader = LinearGradient(cx - 24f*unit, cy - 52f*unit, cx + 22f*unit, cy + 4f*unit,
                intArrayOf(0xFFE5FFFF.toInt(), 0xFF75DCE5.toInt(), 0xFF237B91.toInt()),
                null, Shader.TileMode.CLAMP)
            canvas.drawOval(cx - 25f*unit, cy - 62f*unit, cx + 25f*unit, cy + 2f*unit, p)
            p.shader = null
            p.color = 0xFF092637.toInt()
            val hair = Path().apply {
                moveTo(cx - 26f*unit, cy - 30f*unit)
                quadTo(cx - 32f*unit, cy - 66f*unit, cx + 2f*unit, cy - 67f*unit)
                quadTo(cx + 31f*unit, cy - 62f*unit, cx + 27f*unit, cy - 28f*unit)
                quadTo(cx + 15f*unit, cy - 47f*unit, cx - 1f*unit, cy - 47f*unit)
                quadTo(cx - 15f*unit, cy - 42f*unit, cx - 26f*unit, cy - 30f*unit)
                close()
            }
            canvas.drawPath(hair, p)
            p.color = 0xFFBDFCF6.toInt()
            canvas.drawCircle(cx - 9f*unit, cy - 22f*unit, 2.2f*unit, p)
            canvas.drawCircle(cx + 9f*unit, cy - 22f*unit, 2.2f*unit, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.4f*unit
            p.color = 0xAA5FF8EB.toInt()
            canvas.drawRoundRect(cx - 51f*unit, cy - 73f*unit, cx + 51f*unit, cy + 76f*unit, 22f*unit, 22f*unit, p)
            p.style = Paint.Style.FILL
            p.color = 0xFF54F2DF.toInt()
            canvas.drawCircle(cx + kotlin.math.cos(Math.toRadians(pulse.toDouble())).toFloat()*55f*unit,
                cy + 62f*unit, 2.8f*unit, p)
            postInvalidateDelayed(55)
        }
    }

    private inner class OrbView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var phase = 0f
        init {
            alpha = 0f
            scaleX = 0.72f
            scaleY = 0.72f
            cameraDistance = dp(900).toFloat()
        }
        fun playIntro() {
            animate().alpha(1f).scaleX(1f).scaleY(1f).rotationY(360f)
                .setDuration(1500).start()
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.355f
            phase = (phase + 1.0f) % 360f

            // Soft cyan atmospheric glow behind the 3D sphere.
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(cx, cy, radius * 1.7f,
                intArrayOf(0x7735F5DC, 0x3335B9FF, Color.TRANSPARENT),
                floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius * 1.7f, paint)
            paint.shader = null

            // Deep shaded sphere with a moving specular highlight.
            paint.shader = RadialGradient(
                cx - radius * (0.32f + 0.06f * kotlin.math.cos(Math.toRadians(phase.toDouble())).toFloat()),
                cy - radius * 0.42f, radius * 1.65f,
                intArrayOf(Color.WHITE, 0xFF5BE7F0.toInt(), 0xFF14759A.toInt(), 0xFF09243E.toInt(), 0xFF030B18.toInt()),
                floatArrayOf(0f, 0.13f, 0.48f, 0.82f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius, paint)
            paint.shader = null

            // Moving longitude curves create a dimensional rotation effect.
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1).toFloat()
            paint.color = 0x665FF8EB
            val tilt = kotlin.math.cos(Math.toRadians(phase.toDouble())).toFloat()
            canvas.save()
            canvas.rotate(-18f, cx, cy)
            val rx = radius * (0.22f + 0.78f * kotlin.math.abs(tilt))
            canvas.drawOval(cx - rx, cy - radius, cx + rx, cy + radius, paint)
            canvas.restore()
            canvas.save()
            canvas.rotate(phase * 0.45f, cx, cy)
            paint.color = 0x557CEBFF
            canvas.drawOval(cx - radius, cy - radius * 0.38f, cx + radius, cy + radius * 0.38f, paint)
            canvas.restore()

            // Outer rotating orbital rings.
            paint.color = 0xAA55EEDF.toInt()
            paint.strokeWidth = dp(1.4f.toInt()).toFloat()
            canvas.save()
            canvas.rotate(phase, cx, cy)
            canvas.drawOval(cx - radius * 1.35f, cy - radius * 0.48f,
                cx + radius * 1.35f, cy + radius * 0.48f, paint)
            canvas.restore()
            canvas.save()
            canvas.rotate(-phase * 0.72f + 55f, cx, cy)
            canvas.drawOval(cx - radius * 0.48f, cy - radius * 1.34f,
                cx + radius * 0.48f, cy + radius * 1.34f, paint)
            canvas.restore()

            // Bright moving satellite and central BLACK AI mark.
            paint.style = Paint.Style.FILL
            paint.color = 0xFF54F2DF.toInt()
            val angle = Math.toRadians(phase.toDouble())
            canvas.drawCircle(cx + kotlin.math.cos(angle).toFloat() * radius * 1.35f,
                cy + kotlin.math.sin(angle).toFloat() * radius * 0.48f, dp(4).toFloat(), paint)
            paint.color = 0xFFE8FFFF.toInt()
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = radius * 0.72f
            canvas.drawText("B", cx, cy + radius * 0.25f, paint)
            postInvalidateDelayed(32)
        }
    }

    private fun sendTypedMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText("")
        handleMessage(message)
    }

    private fun handleMessage(message: String) {
        addMessage("আপনি", message)
        val lower = message.lowercase(Locale.ROOT).trim()
            .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")
            .replace(Regex("[.!?,。！？]+$"), "").trim()
        when {
            lower == "আসসালামু আলাইকুম" || lower == "আসসালামু আলাইকুম ওয়া রহমাতুল্লাহ" ||
                lower == "assalamu alaikum" || lower == "salam" ->
                answer("ওয়ালাইকুম আসসালাম! কেমন আছেন? কীভাবে সাহায্য করতে পারি?")
            lower in listOf("হ্যালো", "হ্যাল", "হাই", "hello", "hi", "hey") ->
                answer("হ্যালো! আমি BLACK AI AGENT। কীভাবে সাহায্য করতে পারি?")
            lower.contains("সময়") || lower.contains("time") ->
                answer("এখন সময় ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())}।")
            lower.contains("ক্যামেরা") || lower.contains("camera") -> { openCamera(); answer("ক্যামেরা খোলার চেষ্টা করেছি।") }
            lower.contains("সেটিং") || lower.contains("settings") -> { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); answer("ফোনের Settings খুলছি।") }
            lower.contains("মনে রাখ") -> {
                prefs.edit().putString("user_note", message).apply()
                answer("আপনার নোটটি এই ফোনে সংরক্ষণ করেছি।")
            }
            lower.contains("মেমোরি") || lower.contains("memory") -> showMemory()
            lower.contains("ধন্যবাদ") || lower.contains("thank") -> answer("আপনাকে স্বাগতম! আর কোনো সাহায্য লাগলে বলুন।")
            lower.contains("কি করতে পার") || lower.contains("কী করতে পার") || lower == "help" ->
                answer("আমি সময় বলতে, নোট মনে রাখতে, ক্যামেরা ও ফোনের সেটিংস খুলতে এবং ভয়েসে কথা বলতে পারি। উন্নত অনলাইন AI-এর জন্য ঐচ্ছিক API সংযোগ লাগবে।")
            else -> {
                val endpoint = prefs.getString("api_endpoint", "") ?: ""
                val key = readApiKey()
                val model = prefs.getString("api_model", "") ?: ""
                if (endpoint.isBlank() || key.isBlank() || model.isBlank()) {
                    answer("আপনার কথাটি বুঝেছি: “$message”। এই কাজের জন্য অনলাইন AI সংযোগ চালু নেই। সাধারণ কমান্ডগুলো API ছাড়াই ব্যবহার করতে পারবেন; উন্নত AI চাইলে AI সেটিংসে নিজের API সংযোগ দিন।")
                } else askCloudAi(message, endpoint, model, key)
            }
        }
    }

    private fun askCloudAi(message: String, endpoint: String, model: String, key: String) {
        status.text = "●  AI THINKING..."
        Thread {
            var reply: String
            try {
                val url = URL(endpoint)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val payload = JSONObject().apply {
                    put("model", model)
                    put("messages", JSONArray().put(JSONObject().put("role", "system").put("content",
                        "You are BLACK AI AGENT, a helpful and safe Bengali-speaking Android assistant. Answer clearly in Bengali when appropriate. Never claim to have performed a device action unless the app confirms it."))
                        .put(JSONObject().put("role", "user").put("content", message)))
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                if (connection.responseCode !in 200..299) throw Exception("HTTP ${connection.responseCode}: ${body.take(250)}")
                reply = JSONObject(body).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content").trim()
                connection.disconnect()
            } catch (e: Exception) {
                reply = "AI সংযোগে সমস্যা হয়েছে: ${e.message ?: "অজানা সমস্যা"}"
            }
            runOnUiThread {
                status.text = "●  READY"
                answer(reply)
            }
        }.start()
    }

    private fun showAiSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
        }
        fun field(hintText: String, value: String, secret: Boolean = false): EditText {
            return EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                setText(value)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f)
                if (secret) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                box.addView(this, match())
            }
        }
        val endpoint = field("API endpoint", prefs.getString("api_endpoint", "https://api.openai.com/v1/chat/completions") ?: "https://api.openai.com/v1/chat/completions")
        val model = field("Model name (e.g. gpt-4o-mini)", prefs.getString("api_model", "gpt-4o-mini") ?: "gpt-4o-mini")
        val key = field("Paste your provider API key", readApiKey(), true)
        val dialog = AlertDialog.Builder(this)
            .setTitle("AI Connection")
            .setMessage("অনলাইন AI চালাতে provider-এর API key প্রয়োজন। এটি ফ্রি API নয়; provider-এর মূল্য/ফ্রি সীমা প্রযোজ্য। OpenAI-compatible Chat Completions endpoint, model ও key দিন। Key এই ফোনে Android Keystore দিয়ে এনক্রিপ্ট করে রাখা হবে; GitHub-এ যাবে না।")
            .setView(box)
            .setPositiveButton("SAVE", null)
            .setNegativeButton("CANCEL", null)
            .setNeutralButton("TEST CONNECTION", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val ep = endpoint.text.toString().trim()
                val md = model.text.toString().trim()
                val apiKey = key.text.toString().trim()
                if (!ep.startsWith("https://") || !ep.endsWith("/chat/completions")) {
                    endpoint.error = "HTTPS Chat Completions endpoint দিন"
                    return@setOnClickListener
                }
                if (md.isBlank()) { model.error = "Model name দিন"; return@setOnClickListener }
                if (apiKey.isBlank()) { key.error = "API key দিন"; return@setOnClickListener }
                try {
                    writeApiKey(apiKey)
                    prefs.edit().putString("api_endpoint", ep).putString("api_model", md).apply()
                    toast("API সেটিংস নিরাপদে সংরক্ষিত হয়েছে।")
                    dialog.dismiss()
                } catch (e: Exception) {
                    toast("Key নিরাপদে সংরক্ষণ করা যায়নি: ${e.message}")
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                testApiConnection(endpoint.text.toString().trim(), model.text.toString().trim(), key.text.toString().trim())
            }
        }
        dialog.show()
    }

    private fun testApiConnection(endpoint: String, model: String, key: String) {
        if (!endpoint.startsWith("https://") || !endpoint.endsWith("/chat/completions") || model.isBlank() || key.isBlank()) {
            toast("সঠিক HTTPS endpoint, model ও API key দিন।")
            return
        }
        status.text = "●  TESTING API..."
        Thread {
            var result: String
            try {
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 20000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val payload = JSONObject().apply {
                    put("model", model)
                    put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "Reply with exactly: BLACK AI connection successful")))
                    put("max_tokens", 40)
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                connection.disconnect()
                if (code in 200..299) {
                    val answer = JSONObject(body).optJSONArray("choices")?.optJSONObject(0)
                        ?.optJSONObject("message")?.optString("content").orEmpty()
                    result = if (answer.isNotBlank()) "সংযোগ সফল! AI উত্তর দিয়েছে: ${answer.take(160)}"
                        else "HTTP $code: সংযোগ হয়েছে, তবে provider-এর উত্তর পড়া যায়নি।"
                } else result = "সংযোগ ব্যর্থ (HTTP $code): ${body.take(240)}"
            } catch (e: Exception) {
                result = "সংযোগ ব্যর্থ: ${e.message ?: "নেটওয়ার্ক বা endpoint সমস্যা"}"
            }
            runOnUiThread { status.text = "●  READY"; AlertDialog.Builder(this).setTitle("API Test Result").setMessage(result).setPositiveButton("OK", null).show() }
        }.start()
    }

    private fun apiSecretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "black_ai_agent_api_key"
        val existing = store.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private fun writeApiKey(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, apiSecretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("api_key_cipher", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString("api_key_iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .remove("api_key").apply()
    }

    private fun readApiKey(): String {
        return try {
            val encrypted = prefs.getString("api_key_cipher", null) ?: return prefs.getString("api_key", "") ?: ""
            val iv = prefs.getString("api_key_iv", null) ?: return ""
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, apiSecretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) { "" }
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
                override fun onEndOfSpeech() { status.text = "●  AI THINKING..." }
                override fun onError(error: Int) { status.text = "●  READY"; toast("কথা বোঝা যায়নি। আবার চেষ্টা করুন।") }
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
        } catch (e: Exception) { status.text = "●  READY"; toast("মাইক্রোফোন চালু করা যায়নি: ${e.message}") }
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
        } catch (_: Exception) { toast("স্ক্রিন ক্যাপচার অনুমতি খোলা যায়নি।") }
    }

    @Deprecated("Android callback for MediaProjection consent")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 72) {
            if (resultCode == RESULT_OK && data != null) {
                toast("স্ক্রিন ক্যাপচারের অনুমতি দেওয়া হয়েছে। লাইভ স্ক্রিন বিশ্লেষণ এখনো যুক্ত হয়নি।")
            } else toast("স্ক্রিন ক্যাপচার বাতিল হয়েছে।")
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        toast("BLACK AI-কে Accessibility অনুমতি না দিলে সে অন্য অ্যাপের UI নিয়ন্ত্রণ করতে পারবে না।")
    }

    private fun showMemory() {
        val note = prefs.getString("user_note", "কোনো নোট সংরক্ষিত নেই।")
        val count = prefs.getInt("message_count", 0)
        answer("সংরক্ষিত নোট: $note\nএই সেশনে বার্তা: $count")
    }

    private fun clearMemory() {
        prefs.edit().remove("user_note").remove("transcript").putInt("message_count", 0).apply()
        transcript.text = ""
        answer("চ্যাট ও লোকাল নোট মুছে দেওয়া হয়েছে।")
    }

    private fun answer(message: String) {
        addMessage("BLACK AI", message)
        speak(message)
    }

    private fun addMessage(sender: String, message: String) {
        val line = "$sender: $message"
        val entries = (transcript.text.toString().split("\n\n") + line)
            .filter { it.isNotBlank() }.takeLast(12)
        transcript.text = entries.joinToString("\n\n")
        prefs.edit().putString("transcript", transcript.text.toString())
            .putInt("message_count", prefs.getInt("message_count", 0) + 1).apply()
    }

    private fun restoreTranscript() {
        val saved = prefs.getString("transcript", null)
        if (!saved.isNullOrBlank()) transcript.text = saved.split("\n\n").takeLast(12).joinToString("\n\n")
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
        setColor(color); setStroke(dp(1), stroke); cornerRadius = dp(14).toFloat()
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
