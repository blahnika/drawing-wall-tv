package com.drawingwall

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import org.opencv.android.OpenCVLoader
import java.io.File
import java.io.IOException
import java.net.BindException
import java.net.Inet4Address
import java.net.NetworkInterface

/** Runs the web server and shows its /tv page full screen. */
class MainActivity : Activity() {

    private var web: WebView? = null
    private var server: WallServer? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Thread({ startServer() }, "wall-start").start()
    }

    private fun startServer() {
        try {
            check(OpenCVLoader.initLocal()) { "The image library didn't load." }
            val s = openServer() ?: return
            runOnUiThread {
                if (isDestroyed) {
                    s.stop()
                } else {
                    server = s
                    showWall()
                }
            }
        } catch (e: Throwable) {       // Throwable: a missing native library is an Error
            Log.e(TAG, "Start failed", e)
            runOnUiThread { if (!isDestroyed) showMessage(getString(R.string.start_failed, e.message ?: e.toString())) }
        }
    }

    /**
     * Reopening the app quickly can start this before the old Activity has released the port, so a
     * busy port is retried. Each try reloads the saved drawings. Null if this Activity has closed.
     */
    private fun openServer(): WallServer? {
        val giveUp = SystemClock.elapsedRealtime() + PORT_WAIT_MS
        while (!isDestroyed) {
            val s = WallServer(
                WallServer.PORT,
                Scanner { asset("masks/$it.png") ?: error("Missing mask for $it") },
                DrawingStore(File(filesDir, "drawings")),
                ::asset,
                { lanAddress()?.let { "http://$it:${WallServer.PORT}" } },
                { Log.e(TAG, "Request failed", it) },
            )
            try {
                s.start(SOCKET_TIMEOUT_MS, true)
                return s
            } catch (e: BindException) {
                if (SystemClock.elapsedRealtime() > giveUp) throw e
                Thread.sleep(250)
            }
        }
        return null
    }

    @SuppressLint("SetJavaScriptEnabled")     // only this app's own pages are loaded
    private fun showWall() {
        web?.destroy()
        val view = WebView(this)
        view.setBackgroundColor(Color.BLACK)
        view.settings.javaScriptEnabled = true
        view.webViewClient = object : WebViewClient() {
            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (Build.VERSION.SDK_INT >= 26) Log.w(TAG, "Page process ended, crashed=${detail.didCrash()}")
                if (!isDestroyed) showWall()
                return true
            }
        }
        web = view
        setContentView(view)
        hideBars()
        view.loadUrl("http://127.0.0.1:${WallServer.PORT}/tv")
    }

    private fun showMessage(text: String) = setContentView(TextView(this).apply {
        this.text = text
        textSize = 24f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setPadding(96, 96, 96, 96)
    })

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val select = event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER
        if (!select || web == null) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) web?.evaluateJavascript("toggleHelp()", null)
        return true
    }

    override fun onResume() {
        super.onResume()
        web?.onResume()
    }

    override fun onPause() {
        web?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        server?.let { s -> Thread { s.stop() }.start() }
        web?.destroy()
        web = null
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @Suppress("DEPRECATION")                  // the replacement needs API 30
    private fun hideBars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    private fun asset(path: String): ByteArray? =
        try { assets.open(path).use { it.readBytes() } } catch (e: IOException) { null }

    /** This device's home network address, preferring a wired connection. */
    private fun lanAddress(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isPointToPoint }
            .sortedBy { if (it.name.startsWith("eth")) 0 else if (it.name.startsWith("wlan")) 1 else 2 }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
    } catch (e: IOException) { null }

    private companion object {
        const val TAG = "DrawingWall"
        const val SOCKET_TIMEOUT_MS = 30_000
        const val PORT_WAIT_MS = 15_000
    }
}
