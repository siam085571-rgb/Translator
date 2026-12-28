package com.siam.commentx

import android.app.Activity
import android.content.*
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class MainActivity : Activity() {

    private val bg = Color.rgb(8, 7, 25)
    private val card = Color.rgb(25, 22, 54)
    private val purple = Color.rgb(137, 45, 255)
    private val blue = Color.rgb(55, 91, 255)
    private val white = Color.WHITE
    private val muted = 0xFFBDB6E0.toInt()

    private var tts: TextToSpeech? = null
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        home()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }

    private fun label(
        s: String,
        size: Float = 16f,
        color: Int = white
    ): TextView {
        return TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            setPadding(12, 10, 12, 10)
        }
    }

    private fun button(
        s: String,
        color: Int = purple,
        act: () -> Unit
    ): Button {
        return Button(this).apply {
            text = s
            setTextColor(white)
            setBackgroundColor(color)
            setOnClickListener { act() }
        }
    }

    private fun box(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(card)
        }
    }

    private fun screen(title: String): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 12)
            setBackgroundColor(bg)
        }

        root.addView(label(title, 24f))

        setContentView(
            ScrollView(this).apply {
                isFillViewport = true
                addView(root)
            }
        )

        return root
    }

    private fun home() {
        val r = screen("CommentX ✦")

        r.addView(label("TRANSLATE • COMMENT • CONNECT", 12f, muted))

        val hero = box()
        hero.addView(label("Speak in Bangla,\nComment in English! 🚀", 25f))
        hero.addView(label("Fast translation • Auto Copy • Free", 14f, muted))
        r.addView(hero)

        r.addView(button("✦  Start Translating", blue) {
            translator()
        })

        r.addView(button("◷  Translation History", card) {
            history()
        })

        r.addView(button("⚙  Settings", card) {
            settings()
        })

        r.addView(button("ⓘ  About CommentX", card) {
            about()
        })

        r.addView(label("♛  100% Free • Purple Neon Edition ❤️", 13f, 0xFFFFD54F.toInt()))

        nav(r, "Translate")
    }

    private fun translator() {
        val r = screen("←  Translate")

        val modes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        modes.addView(button("বাংলা → English", purple) {
            Toast.makeText(this, "Auto-detect is enabled", Toast.LENGTH_SHORT).show()
        })

        modes.addView(button("English → বাংলা", blue) {
            Toast.makeText(this, "Auto-detect is enabled", Toast.LENGTH_SHORT).show()
        })

        r.addView(modes)

        val input = EditText(this).apply {
            hint = "বাংলা বা English লিখুন…"
            setTextColor(white)
            setHintTextColor(muted)
            minLines = 4
            maxLines = 7
            gravity = Gravity.TOP
            setPadding(16, 16, 16, 16)
            setBackgroundColor(card)
        }

        r.addView(input)

        r.addView(label("✦  Translation Result", 14f, 0xFF8C7AFF.toInt()))

        val result = label("অনুবাদ এখানে দেখাবে", 18f)
        val outBox = box()
        outBox.addView(result)
        r.addView(outBox)

        // Button is created first; listener is attached separately.
        val translateBtn = button("✦  Translate + Auto Copy", blue) {}
        r.addView(translateBtn)

        translateBtn.setOnClickListener {

            val text = input.text.toString().trim()

            if (text.isEmpty()) {
                Toast.makeText(this, "আগে লেখা দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            translateBtn.isEnabled = false
            result.text = "অনুবাদ হচ্ছে…"

            Thread {
                var connection: HttpURLConnection? = null

                try {
                    val lang =
                        if (text.any { it in '\u0980'..'\u09FF' })
                            "bn|en"
                        else
                            "en|bn"

                    val q = URLEncoder.encode(text, "UTF-8")

                    val url = URL(
                        "https://api.mymemory.translated.net/get?q=$q&langpair=$lang"
                    )

                    connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 12000
                    connection.readTimeout = 12000
                    connection.setRequestProperty("User-Agent", "CommentX Android")

                    val data = connection.inputStream.bufferedReader().use {
                        it.readText()
                    }

                    val translated = JSONObject(data)
                        .getJSONObject("responseData")
                        .getString("translatedText")

                    runOnUiThread {
                        result.text = translated
                        copy(translated)
                        saveHistory(text, translated)

                        translateBtn.isEnabled = true

                        Toast.makeText(
                            this,
                            "✓ Copied to clipboard!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        result.text = "অনুবাদ হয়নি। ইন্টারনেট বা API limit চেক করুন।"
                        translateBtn.isEnabled = true
                    }
                } finally {
                    connection?.disconnect()
                }
            }.start()
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        actions.addView(button("▣ Copy", card) {
            copy(result.text.toString())
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        })

        actions.addView(button("↗ Share", card) {
            val i = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, result.text.toString())

            startActivity(Intent.createChooser(i, "Share translation"))
        })

        actions.addView(button("◖ Listen", card) {
            tts?.speak(
                result.text.toString(),
                TextToSpeech.QUEUE_FLUSH,
                null,
                "cx"
            )
        })

        r.addView(actions)

        r.addView(button("Home", card) {
            home()
        })

        nav(r, "Translate")
    }

    private fun copy(s: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("CommentX", s))
    }

    private fun saveHistory(a: String, b: String) {
        val p = getSharedPreferences("cx", 0)
        val arr = JSONArray(p.getString("history", "[]"))

        arr.put(JSONObject().put("a", a).put("b", b))

        while (arr.length() > 30) {
            arr.remove(0)
        }

        p.edit().putString("history", arr.toString()).apply()
    }

    private fun history() {
        val r = screen("◷  Translation History")

        val arr = JSONArray(
            getSharedPreferences("cx", 0).getString("history", "[]")
        )

        if (arr.length() == 0) {
            r.addView(label("এখনও কোনো অনুবাদ নেই।", 16f, muted))
        }

        for (i in arr.length() - 1 downTo 0) {
            val o = arr.getJSONObject(i)
            val c = box()

            c.addView(label(o.getString("a"), 14f, muted))
            c.addView(label(o.getString("b"), 17f))

            c.addView(button("▣ Copy result", purple) {
                copy(o.getString("b"))
                Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
            })

            r.addView(c)
        }

        r.addView(button("Clear History", card) {
            getSharedPreferences("cx", 0)
                .edit()
                .putString("history", "[]")
                .apply()

            history()
        })

        r.addView(button("Home", card) {
            home()
        })

        nav(r, "History")
    }

    private fun settings() {
        val r = screen("⚙  Settings")

        val c = box()
        c.addView(label("Floating Popup", 18f))
        c.addView(label("Show CommentX bubble over YouTube", 13f, muted))
        r.addView(c)

        r.addView(button("Allow Floating Permission", blue) {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                Toast.makeText(
                    this,
                    "Permission already enabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })

        r.addView(button("Start Popup", purple) {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, FloatingService::class.java))
            } else {
                Toast.makeText(this, "আগে permission দিন", Toast.LENGTH_SHORT).show()
            }
        })

        r.addView(button("Stop Popup", card) {
            stopService(Intent(this, FloatingService::class.java))
        })

        val info = box()

        info.addView(label("Auto Copy  •  On", 16f))
        info.addView(label("Translation History  •  Last 30 items", 14f, muted))
        info.addView(label("Translation  •  MyMemory Free API", 14f, muted))
        info.addView(label("Internet required • No paid API key", 14f, muted))

        r.addView(info)

        r.addView(button("Home", card) {
            home()
        })

        nav(r, "Settings")
    }

    private fun about() {
        val r = screen("ⓘ  About CommentX")

        r.addView(
            label(
                "CommentX helps you translate Bangla and English for YouTube comments.",
                17f
            )
        )

        r.addView(
            label(
                "Free API • Floating Popup • Auto Copy • History • Share • Text-to-Speech",
                14f,
                muted
            )
        )

        r.addView(button("Home", card) {
            home()
        })
    }

    private fun nav(r: LinearLayout, active: String) {
        val n = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        n.addView(button("⌂ Translate", if (active == "Translate") purple else card) {
            translator()
        })

        n.addView(button("◷ History", if (active == "History") purple else card) {
            history()
        })

        n.addView(button("⚙ Settings", if (active == "Settings") purple else card) {
            settings()
        })

        r.addView(n)
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
