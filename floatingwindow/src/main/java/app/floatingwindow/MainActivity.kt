package app.floatingwindow

import android.app.Activity
import android.content.pm.PackageManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import rikka.shizuku.Shizuku
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private val apps = mutableListOf<AppEntry>()
    private var selected: AppEntry? = null
    private val permissionCode = 7401

    private val binderListener = Shizuku.OnBinderReceivedListener { updateStatus() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { updateStatus() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == permissionCode) {
            updateStatus()
            toastStatus(if (grantResult == PackageManager.PERMISSION_GRANTED) "Shizuku permission granted." else "Shizuku permission denied.")
        }
    }

    data class AppEntry(val label: String, val packageName: String, val component: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        buildUi()
        loadApps()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(12))
            setBackgroundColor(Color.rgb(15, 17, 24))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(18))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(text("FREEFORM LAUNCHER", 23, Color.WHITE, true))
        content.addView(text("Launch apps in Android floating-window mode", 13, 0xFFADB5C5.toInt()).apply {
            setPadding(0, dp(5), 0, dp(16))
        })

        status = text("Checking Shizuku…", 14, 0xFFFFC66D.toInt(), true)
        status.setPadding(dp(13), dp(13), dp(13), dp(13))
        status.setBackgroundColor(0xFF242A38.toInt())
        content.addView(status, marginBottom(12))

        content.addView(actionButton("1 · Connect / grant Shizuku permission") {
            if (!Shizuku.pingBinder()) {
                toastStatus("Start Shizuku first, then return here.")
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(permissionCode)
            } else {
                toastStatus("Shizuku is already authorized.")
            }
            updateStatus()
        }, marginBottom(8))

        content.addView(actionButton("2 · Enable Freeform + force resizable") {
            runShell("settings put global enable_freeform_support 1; settings put global force_resizable_activities 1") { output ->
                toastStatus("Settings command finished. " + output.take(180))
            }
        }, marginBottom(8))

        content.addView(text("If your phone requires it, enable Developer options → Force activities to be resizable / Freeform windows, then reboot.", 12, 0xFF9BA5B8.toInt()).apply {
            setPadding(0, 0, 0, dp(14))
        })

        content.addView(text("INSTALLED APPS", 15, Color.WHITE, true).apply {
            setPadding(0, dp(4), 0, dp(8))
        })
        search = EditText(this).apply {
            hint = "Search apps…"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8F98AA.toInt())
            setBackgroundColor(0xFF242A38.toInt())
            setPadding(dp(12), 0, dp(12), 0)
            addTextChangedListener(SimpleTextWatcher { renderApps(it) })
        }
        content.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })

        content.addView(actionButton("Refresh app list") { loadApps() }, marginBottom(8))
        content.addView(actionButton("3 · Force selected app to be resizable") {
            val app = selected
            if (app == null) {
                toastStatus("Select an app first.")
            } else {
                runShell("am compat enable FORCE_RESIZE_APP '${app.packageName}'") { output ->
                    toastStatus(output.ifBlank { "No output from Android compatibility manager." }.take(260))
                }
            }
        }, marginBottom(8))

        content.addView(actionButton("4 · Launch selected app in Freeform") {
            val app = selected
            if (app == null) {
                toastStatus("Select an app first.")
            } else {
                runShell("am start --windowingMode 5 -n '${app.component}'") { output ->
                    toastStatus(output.ifBlank { "Launch command sent." }.take(260))
                }
            }
        }, marginBottom(12))
        content.addView(text("BACKGROUND MANAGER · EXPERIMENTAL", 16, Color.WHITE, true).apply {
            setPadding(0, dp(4), 0, dp(8))
        })
        content.addView(text("Starts the selected app normally. It does not open it in a floating window or relaunch it when you switch away.", 12, 0xFFADB5C5.toInt()).apply {
            setPadding(0, 0, 0, dp(8))
        })
        val screenOffCheck = CheckBox(this).apply {
            text = "Screen-off test · keep CPU awake"
            setTextColor(Color.WHITE)
            isChecked = false
        }
        content.addView(screenOffCheck, marginBottom(6))
        content.addView(actionButton("5 · Start background guard for selected app") {
            val app = selected
            if (app == null) toastStatus("Select an app first.")
            else if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                toastStatus("Connect Shizuku and grant permission first.")
            } else {
                val commands = "cmd deviceidle whitelist +${app.packageName}; am set-inactive ${app.packageName} false; am set-standby-bucket ${app.packageName} active"
                runShell(commands) { output ->
                    val intent = Intent(this, BackgroundGuardService::class.java).apply {
                        action = BackgroundGuardService.ACTION_START
                        putExtra(BackgroundGuardService.EXTRA_PACKAGE, app.packageName)
                        putExtra(BackgroundGuardService.EXTRA_LABEL, app.label)
                        putExtra(BackgroundGuardService.EXTRA_KEEP_AWAKE, screenOffCheck.isChecked)
                    }
                    try {
                        startForegroundService(intent)
                        toastStatus("Background guard started. Screen-off test: " + if (screenOffCheck.isChecked) "ON" else "OFF" + "\n" + output.take(300))
                    } catch (e: Exception) {
                        toastStatus("Could not start guard: " + e.message)
                    }
                }
            }
        }, marginBottom(8))
        content.addView(actionButton("6 · Stop background guard") {
            stopService(Intent(this, BackgroundGuardService::class.java))
            toastStatus("Stop requested.")
        }, marginBottom(8))
        content.addView(text("Partial CPU wake lock keeps the processor awake, not the display. It can use extra battery and cannot guarantee that Android or the game server keeps the session alive.", 11, 0xFFFFC66D.toInt()).apply {
            setPadding(0, dp(2), 0, dp(14))
        })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        setContentView(root)
    }

    private fun loadApps() {
        apps.clear()
        val pm = packageManager
        val installed = try {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        } catch (_: Exception) {
            emptyList()
        }
        for (info in installed) {
            if (info.packageName == packageName) continue
            val intent = pm.getLaunchIntentForPackage(info.packageName) ?: continue
            val component = intent.component ?: continue
            val label = try { pm.getApplicationLabel(info).toString() } catch (_: Exception) { info.packageName }
            apps.add(AppEntry(label, info.packageName, component.flattenToString()))
        }
        apps.sortBy { it.label.lowercase(Locale.getDefault()) }
        renderApps(search.text.toString())
    }

    private fun renderApps(query: String) {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val filtered = apps.filter {
            it.label.contains(query, true) || it.packageName.contains(query, true)
        }
        if (filtered.isEmpty()) {
            list.addView(text("No launchable apps found.", 13, 0xFFADB5C5.toInt()))
            return
        }
        filtered.forEach { app ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(11), dp(13), dp(11))
                setBackgroundColor(if (selected?.packageName == app.packageName) 0xFF35415A.toInt() else 0xFF202633.toInt())
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selected = app
                    renderApps(search.text.toString())
                }
            }
            item.addView(text(app.label, 15, Color.WHITE, true))
            item.addView(text(app.packageName, 11, 0xFF9BA5B8.toInt()))
            list.addView(item, marginBottom(6))
        }
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val connected = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = connected && try { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Exception) { false }
        status.text = when {
            granted -> "● Shizuku connected · permission granted"
            connected -> "● Shizuku running · permission required"
            else -> "○ Shizuku not running"
        }
        status.setTextColor(if (granted) 0xFF79D6A4.toInt() else 0xFFFFC66D.toInt())
    }

    private fun runShell(command: String, done: (String) -> Unit) {
        if (!Shizuku.pingBinder()) {
            toastStatus("Start Shizuku first.")
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(permissionCode)
            return
        }
        thread {
            val result = try {
                val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
                val stdout = process.inputStream.bufferedReader().readText()
                val stderr = process.errorStream.bufferedReader().readText()
                val exitCode = process.waitFor()
                val details = (stdout + if (stderr.isNotBlank()) "\n" + stderr else "").trim()
                "Exit code: $exitCode" + if (details.isNotBlank()) "\n$details" else ""
            } catch (e: Exception) {
                "Error: ${e.message}"
            }
            runOnUiThread { done(result) }
        }
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setOnClickListener { action() }
        }

    private fun text(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun marginBottom(value: Int) = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = dp(value)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private class SimpleTextWatcher(private val changed: (String) -> Unit) : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            changed(s?.toString().orEmpty())
        }
        override fun afterTextChanged(s: Editable?) = Unit
    }

    private fun toastStatus(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
