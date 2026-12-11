package com.finch.floatapp

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.*
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(Bridge(), "Android")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class Bridge {
        @JavascriptInterface fun getApps(): String {
            val result = JSONArray()
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val info = ri.activityInfo
                val item = JSONObject()
                item.put("name", ri.loadLabel(pm).toString())
                item.put("package", info.packageName)
                item.put("icon", "")
                result.put(item)
            }
            return result.toString()
        }

        @JavascriptInterface fun launchApp(pkg: String) {
            runOnUiThread {
                try {
                    val launch = packageManager.getLaunchIntentForPackage(pkg)
                    if (launch != null) startActivity(launch)
                    else Toast.makeText(this@MainActivity, "App cannot be launched", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Unable to open app", Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface fun overlayGranted(): Boolean =
            Settings.canDrawOverlays(this@MainActivity)

        @JavascriptInterface fun requestOverlay() {
            runOnUiThread {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                    startActivity(i)
                }
            }
        }

        @JavascriptInterface fun startFloating(kind: String) {
            runOnUiThread {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    requestOverlay()
                    Toast.makeText(this@MainActivity, "Allow display over other apps, then tap Float again.", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                val i = Intent(this@MainActivity, FloatService::class.java)
                i.putExtra("kind", kind)
                startService(i)
            }
        }

        @JavascriptInterface fun openSplitInstructions() {
            runOnUiThread {
                Toast.makeText(this@MainActivity,
                    "Open an app, then use Android Recents > app icon > Split screen (if supported).",
                    Toast.LENGTH_LONG).show()
            }
        }
    }
}
