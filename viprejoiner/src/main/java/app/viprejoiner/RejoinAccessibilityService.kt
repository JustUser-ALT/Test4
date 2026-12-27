package app.viprejoiner

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView

class RejoinAccessibilityService : AccessibilityService() {
    private val prefs by lazy { getSharedPreferences("vip_rejoiner", MODE_PRIVATE) }
    private var statusView: TextView? = null
    private var lastLaunchAt = 0L
    private var lastStatus = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        showStatusOverlay()
        updateStatus()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        updateStatus()
        if (!prefs.getBoolean("enabled", false)) return
        if (event.packageName?.toString() != "com.roblox.client") return

        val link = prefs.getString("server_link", null) ?: return
        val text = StringBuilder()
        event.text?.forEach { text.append(it).append(' ') }
        val root = rootInActiveWindow
        if (root != null) {
            collectText(root, text, 0)
            root.recycle()
        }
        val normalized = text.toString().lowercase()
        if (!looksLikeDisconnect(normalized)) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < 20000L) return
        lastLaunchAt = now
        prefs.edit().putString("last_event", normalized.take(180)).apply()
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(intent)
            setOverlayText("VIP REJOIN: REJOINING", true)
        } catch (_: Exception) {
            setOverlayText("VIP REJOIN: ACTIVE", true)
        }
    }

    private fun collectText(node: AccessibilityNodeInfo, out: StringBuilder, depth: Int) {
        if (depth > 18) return
        node.text?.let { out.append(it).append(' ') }
        node.contentDescription?.let { out.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectText(child, out, depth + 1)
            child.recycle()
        }
    }

    private fun looksLikeDisconnect(text: String): Boolean {
        val patterns = listOf(
            "disconnected", "you were kicked", "kicked from", "connection error",
            "lost connection", "unable to connect", "failed to connect",
            "error code 277", "error 277", "error code 268", "error 268",
            "server shut down", "reconnect", "отключ", "вы были исключ",
            "ошибка соединения", "потеряно соединение", "не удалось подключ"
        )
        return patterns.any { text.contains(it) }
    }

    private fun showStatusOverlay() {
        if (statusView != null) return
        val view = TextView(this).apply {
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 8, 12, 8)
            setBackgroundColor(0xFF176B43.toInt())
            elevation = 12f
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 12
            y = 110
        }
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view, params)
            statusView = view
        } catch (_: Exception) {
            statusView = null
        }
    }

    private fun updateStatus() {
        val enabled = prefs.getBoolean("enabled", false) &&
            !prefs.getString("server_link", "").isNullOrBlank()
        setOverlayText(if (enabled) "VIP REJOIN: ON" else "VIP REJOIN: OFF", enabled)
    }

    private fun setOverlayText(value: String, active: Boolean) {
        lastStatus = value
        statusView?.post {
            statusView?.text = value
            statusView?.setBackgroundColor(if (active) 0xFF176B43.toInt() else 0xFF9B3038.toInt())
        }
    }

    override fun onInterrupt() {
        setOverlayText("VIP REJOIN: OFF", false)
    }

    override fun onDestroy() {
        try {
            statusView?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        } catch (_: Exception) { }
        statusView = null
        super.onDestroy()
    }
}
