package app.viprejoiner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("vip_rejoiner", MODE_PRIVATE) }
    private lateinit var linkInput: EditText
    private lateinit var statusText: TextView
    private lateinit var infoText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        linkInput.setText(prefs.getString("server_link", ""))
        linkInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val raw = s?.toString()?.trim().orEmpty()
                val parsed = parseVipLink(raw)
                if (parsed != null) {
                    prefs.edit()
                        .putString("server_link", raw)
                        .putString("place_id", parsed.first)
                        .putString("private_code", parsed.second)
                        .apply()
                    infoText.text = "VIP link recognized and saved automatically\\nPlace ID: " + parsed.first + "\\nVIP code: " + parsed.second
                    refreshStatus()
                } else if (raw.isNotEmpty()) {
                    infoText.text = "Waiting for a complete Roblox VIP server link..."
                } else {
                    infoText.text = ""
                }
            }
        })
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) refreshStatus()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF101319.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "ROBLOX VIP REJOINER"
            textSize = 23f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 8)
        }
        val subtitle = TextView(this).apply {
            text = "Automatic private-server reconnect"
            textSize = 14f
            setTextColor(0xFF9AA4B2.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }
        statusText = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(16, 14, 16, 14)
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF8E3038.toInt())
        }
        linkInput = EditText(this).apply {
            hint = "Paste Roblox VIP server link"
            setHintTextColor(0xFF8B929E.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            setPadding(14, 12, 14, 12)
            setBackgroundColor(0xFF202631.toInt())
        }
        infoText = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFB8C0CC.toInt())
            setPadding(4, 12, 4, 18)
        }

        content.addView(title, matchWrap())
        content.addView(subtitle, matchWrap())
        content.addView(statusText, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 22 })
        content.addView(label("VIP server link"))
        content.addView(linkInput, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        content.addView(actionButton("SAVE LINK & EXTRACT ID") { saveLink() })
        content.addView(infoText, matchWrap())
        content.addView(actionButton("ENABLE REJOIN") {
            if (prefs.getString("server_link", "").isNullOrBlank()) {
                infoText.text = "Paste and save a VIP server link first."
            } else {
                prefs.edit().putBoolean("enabled", true).apply()
                refreshStatus()
                openAccessibilitySettings()
            }
        })
        content.addView(actionButton("DISABLE REJOIN") {
            prefs.edit().putBoolean("enabled", false).apply()
            refreshStatus()
        })
        content.addView(actionButton("ACCESSIBILITY SETTINGS") { openAccessibilitySettings() })
        content.addView(actionButton("OPEN VIP SERVER NOW") { openSavedServer() })
        val note = TextView(this).apply {
            text = "Keep the Accessibility service enabled. Android may still restrict background launches or stop apps under aggressive battery management."
            textSize = 12f
            setTextColor(0xFF8993A2.toInt())
            setPadding(4, 22, 4, 8)
        }
        content.addView(note, matchWrap())
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 14f
        setTextColor(0xFFE0E5EC.toInt())
        gravity = Gravity.START
        setPadding(2, 4, 2, 8)
    }

    private fun actionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        textSize = 14f
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 7; bottomMargin = 7 }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun saveLink() {
        val raw = linkInput.text.toString().trim()
        val parsed = parseVipLink(raw)
        if (parsed == null) {
            infoText.text = "Invalid link. Expected a Roblox /games/PLACE_ID link with privateServerLinkCode."
            return
        }
        prefs.edit()
            .putString("server_link", raw)
            .putString("place_id", parsed.first)
            .putString("private_code", parsed.second)
            .apply()
        infoText.text = "Saved successfully\nPlace ID: " + parsed.first + "\nVIP code: " + parsed.second
        refreshStatus()
    }

    private fun parseVipLink(raw: String): Pair<String, String>? {
        return try {
            val uri = Uri.parse(raw)
            val host = uri.host?.lowercase() ?: return null
            if (host != "roblox.com" && host != "www.roblox.com" && host != "m.roblox.com") return null
            val segments = uri.pathSegments
            if (segments.size < 2 || segments[0] != "games") return null
            val placeId = segments[1]
            val code = uri.getQueryParameter("privateServerLinkCode") ?: return null
            if (!placeId.all { it.isDigit() } || code.isBlank()) return null
            Pair(placeId, code)
        } catch (_: Exception) {
            null
        }
    }

    private fun refreshStatus() {
        val enabled = prefs.getBoolean("enabled", false)
        val serviceEnabled = isAccessibilityServiceEnabled()
        val ready = enabled && serviceEnabled && !prefs.getString("server_link", "").isNullOrBlank()
        statusText.text = if (ready) "● REJOIN ACTIVE" else "● REJOIN INACTIVE"
        statusText.setBackgroundColor(if (ready) 0xFF176B43.toInt() else 0xFF8E3038.toInt())
        if (!serviceEnabled && enabled) {
            infoText.text = "Rejoin is armed, but Accessibility permission is not enabled yet."
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = packageName + "/" + RejoinAccessibilityService::class.java.name
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openSavedServer() {
        val link = prefs.getString("server_link", null) ?: return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (_: Exception) {
            infoText.text = "Could not open the saved Roblox link."
        }
    }
}
