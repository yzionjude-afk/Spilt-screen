package com.finch.floatapp

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.content.Context

class FloatService : Service() {
    private val windows = mutableListOf<View>()
    private lateinit var wm: WindowManager

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val kind = intent?.getStringExtra("kind") ?: "notes"
        showWindow(kind)
        return START_NOT_STICKY
    }

    private fun params(width: Int, height: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        return WindowManager.LayoutParams(
            width, height, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 35 + windows.size * 22
            y = 140 + windows.size * 35
        }
    }

    private fun showWindow(kind: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(27, 30, 36))
            elevation = 16f
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 10, 8, 10)
            setBackgroundColor(Color.rgb(24, 190, 125))
        }
        val title = TextView(this).apply {
            text = when(kind) {
                "calculator" -> "FINCH CALCULATOR"
                "browser" -> "FINCH WEB"
                else -> "FINCH NOTES"
            }
            setTextColor(Color.BLACK)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        val close = TextView(this).apply {
            text = "  ✕  "
            textSize = 18f
            setTextColor(Color.BLACK)
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(close)
        root.addView(header)

        val content: View = when(kind) {
            "calculator" -> calculatorView()
            "browser" -> browserView()
            else -> notesView()
        }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        val lp = params(300, 330)
        try {
            wm.addView(root, lp)
            windows.add(root)
        } catch (_: Exception) { stopSelf() }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        header.setOnTouchListener { _, e ->
            when(e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x; startY = lp.y
                    touchX = e.rawX; touchY = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (e.rawX - touchX).toInt()
                    lp.y = startY + (e.rawY - touchY).toInt()
                    try { wm.updateViewLayout(root, lp) } catch (_: Exception) {}
                    true
                }
                else -> true
            }
        }
        close.setOnClickListener {
            try { wm.removeView(root) } catch (_: Exception) {}
            windows.remove(root)
            if (windows.isEmpty()) stopSelf()
        }
    }

    private fun notesView(): View = EditText(this).apply {
        hint = "Type notes here..."
        setHintTextColor(Color.LTGRAY)
        setTextColor(Color.WHITE)
        textSize = 15f
        gravity = Gravity.TOP
        setPadding(12, 12, 12, 12)
        setBackgroundColor(Color.rgb(35, 39, 47))
    }

    private fun calculatorView(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 10, 10, 10)
        }
        val display = EditText(this).apply {
            hint = "0"
            textSize = 24f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            setBackgroundColor(Color.rgb(38, 43, 51))
        }
        box.addView(display)
        val keys = arrayOf("7","8","9","÷","4","5","6","×","1","2","3","−","C","0","=","+")
        for (r in 0 until 4) {
            val row = LinearLayout(this)
            for (c in 0 until 4) {
                val key = keys[r*4+c]
                val b = Button(this).apply { text = key; isAllCaps = false }
                row.addView(b, LinearLayout.LayoutParams(0, 48, 1f))
                b.setOnClickListener {
                    if (key == "C") display.setText("")
                    else if (key == "=") {
                        try {
                            val raw = display.text.toString().replace("×","*").replace("÷","/").replace("−","-")
                            val value = SimpleCalc.eval(raw)
                            display.setText(value.toString())
                        } catch (_: Exception) { display.setText("Error") }
                    } else display.append(key)
                }
            }
            box.addView(row)
        }
        return box
    }

    private fun browserView(): View {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val address = EditText(this).apply {
            hint = "https://example.com"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }
        val go = Button(this).apply { text = "Go" }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = false
            webViewClient = WebViewClient()
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(address)
        layout.addView(go)
        layout.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        go.setOnClickListener {
            var url = address.text.toString().trim()
            if (url.isNotEmpty()) {
                if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://$url"
                web.loadUrl(url)
            }
        }
        return layout
    }

    override fun onDestroy() {
        windows.toList().forEach { try { wm.removeView(it) } catch (_: Exception) {} }
        windows.clear()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}

private object SimpleCalc {
    fun eval(s: String): Double {
        // Small safe arithmetic parser: + - * / and parentheses.
        class Parser(val x: String) {
            var p = 0
            fun spaces() { while (p < x.length && x[p].isWhitespace()) p++ }
            fun expr(): Double {
                var v = term()
                while (true) {
                    spaces()
                    if (p < x.length && (x[p] == '+' || x[p] == '-')) {
                        val op = x[p++]; val n = term()
                        v = if (op == '+') v+n else v-n
                    } else return v
                }
            }
            fun term(): Double {
                var v = atom()
                while (true) {
                    spaces()
                    if (p < x.length && (x[p] == '*' || x[p] == '/')) {
                        val op = x[p++]; val n = atom()
                        v = if (op == '*') v*n else v/n
                    } else return v
                }
            }
            fun atom(): Double {
                spaces()
                if (p < x.length && x[p] == '(') {
                    p++; val v = expr(); spaces()
                    if (p >= x.length || x[p++] != ')') error(")")
                    return v
                }
                val start = p
                if (p < x.length && (x[p] == '+' || x[p] == '-')) p++
                while (p < x.length && (x[p].isDigit() || x[p] == '.')) p++
                if (start == p) error("number")
                return x.substring(start,p).toDouble()
            }
        }
        val parser = Parser(s)
        val result = parser.expr()
        parser.spaces()
        if (parser.p != s.length) error("extra")
        return result
    }
}
