package com.blackcyber.blackaiagent

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(7, 14, 19)
    private val accentColor = Color.rgb(38, 224, 207)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        setContentView(createHome())
    }

    private fun createHome(): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(backgroundColor)
        }

        val title = TextView(this).apply {
            text = "BLACK AI AGENT"
            textSize = 25f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWidth())

        val subtitle = TextView(this).apply {
            text = "YOUR PERSONAL ANDROID ASSISTANT"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 26)
        }
        root.addView(subtitle, matchWidth())

        val avatar = TextView(this).apply {
            text = "◉"
            textSize = 86f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 20)
        }
        root.addView(avatar, matchWidth())

        val status = TextView(this).apply {
            text = "CORE READY • VOICE MODULE NEXT"
            textSize = 12f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        root.addView(status, matchWidth())

        val note = TextView(this).apply {
            text = "প্রথম ধাপের Android ভিত্তি তৈরি হয়েছে। পরবর্তী ধাপে বাংলা Voice, AI Brain, Memory এবং নিরাপদ Phone Control যুক্ত হবে।"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(5f, 1f)
            setPadding(8, 12, 8, 24)
        }
        root.addView(note, matchWidth())

        val features = listOf("MEMORY", "CHAT", "LIVE CAMERA", "SCREEN SHARE", "PHONE CONTROL")
        features.forEach { feature ->
            val item = TextView(this).apply {
                text = "◇   $feature"
                textSize = 14f
                setTextColor(Color.LTGRAY)
                setPadding(18, 14, 18, 14)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(15, 30, 36))
                    setStroke(1, Color.rgb(35, 105, 105))
                    cornerRadius = 18f
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 9
            root.addView(item, params)
        }

        return root
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
}
