package com.siam.commentx

import android.app.Service
import android.content.*
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import android.widget.*
import java.net.*
import org.json.JSONObject

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val b = Button(this).apply {
            text = "CX"
            setTextColor(-1)
            setBackgroundColor(0xFF852DFF.toInt())
            setOnClickListener { openPanel() }
        }

        bubble = b

        try {
            wm.addView(
                b,
                params(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                    18,
                    230
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun params(
        w: Int,
        h: Int,
        g: Int,
        x: Int,
        y: Int
    ): WindowManager.LayoutParams {

        return WindowManager.LayoutParams(
            w,
            h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = g
            this.x = x
            this.y = y
        }
    }

    private fun openPanel() {

        if (panel != null) {
            try {
                wm.removeView(panel)
            } catch (_: Exception) {
            }
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            setBackgroundColor(0xFF191637.toInt())
        }

        val title = TextView(this).apply {
            text = "CommentX ✦"
            textSize = 18f
            setTextColor(-1)
        }

        val input = EditText(this).apply {
            hint = "বাংলা বা English লিখুন"
            minLines = 3
            setTextColor(-1)
            setHintTextColor(0xFFBDB6E0.toInt())
        }

        val output = TextView(this).apply {
            text = "Translation result"
            textSize = 17f
            setTextColor(-1)
            setPadding(4, 12, 4, 12)
        }

        val go = Button(this).apply {
            text = "Translate + Auto Copy"
        }

        val close = Button(this).apply {
            text = "Close"
        }

        box.addView(title)
        box.addView(input)
        box.addView(go)
        box.addView(output)
        box.addView(close)

        panel = box

        try {
            wm.addView(
                box,
                params(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP,
                    0,
                    150
                )
            )
        } catch (_: Exception) {
        }

        go.setOnClickListener {

            val s = input.text.toString().trim()

            if (s.isEmpty()) {
                Toast.makeText(
                    this,
                    "আগে লেখা দিন",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            go.isEnabled = false
            output.text = "Translating…"

            Thread {

                try {

                    val lang =
                        if (s.any { it in '\u0980'..'\u09FF' })
                            "bn|en"
                        else
                            "en|bn"

                    val q = URLEncoder.encode(s, "UTF-8")

                    val c = URL(
                        "https://api.mymemory.translated.net/get?q=$q&langpair=$lang"
                    ).openConnection() as HttpURLConnection

                    c.connectTimeout = 12000
                    c.readTimeout = 12000

                    val t = JSONObject(
                        c.inputStream.bufferedReader().use {
                            it.readText()
                        }
                    ).getJSONObject("responseData")
                        .getString("translatedText")

                    c.disconnect()

                    android.os.Handler(mainLooper).post {

                        output.text = t

                        val clipboard =
                            getSystemService(CLIPBOARD_SERVICE) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("CommentX", t)
                        )

                        go.isEnabled = true

                        Toast.makeText(
                            this,
                            "✓ Copied to clipboard!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } catch (_: Exception) {

                    android.os.Handler(mainLooper).post {

                        output.text =
                            "Translation failed. Check internet/API limit."

                        go.isEnabled = true
                    }
                }

            }.start()
        }

        close.setOnClickListener {

            try {
                wm.removeView(box)
            } catch (_: Exception) {
            }

            panel = null
        }
    }

    override fun onDestroy() {

        try {
            bubble?.let { wm.removeView(it) }
            panel?.let { wm.removeView(it) }
        } catch (_: Exception) {
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
