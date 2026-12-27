package app.floatingwindow

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class BackgroundGuardService : Service() {
    companion object {
        const val ACTION_START = "app.floatingwindow.action.START_GUARD"
        const val EXTRA_PACKAGE = "target_package"
        const val EXTRA_LABEL = "target_label"
        const val EXTRA_KEEP_AWAKE = "keep_cpu_awake"
        private const val CHANNEL_ID = "background_guard"
        private const val NOTIFICATION_ID = 8401
    }

    private val handler = Handler(Looper.getMainLooper())
    private var targetPackage = ""
    private var targetLabel = "Selected app"
    private var wakeLock: PowerManager.WakeLock? = null
    private var checkInProgress = false

    private val checker = object : Runnable {
        override fun run() {
            if (targetPackage.isBlank() || checkInProgress) {
                handler.postDelayed(this, 15000)
                return
            }
            checkInProgress = true
            thread {
                val state = try {
                    if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                        "Monitoring unavailable · Shizuku disconnected"
                    } else {
                        val process = Shizuku.newProcess(arrayOf("sh", "-c", "pidof '" + targetPackage + "'"), null, null)
                        val output = process.inputStream.bufferedReader().readText().trim()
                        val error = process.errorStream.bufferedReader().readText().trim()
                        val code = process.waitFor()
                        if (code == 0 && output.isNotBlank()) "Process detected · PID " + output
                        else if (code == 1) "Process not detected · app may have stopped"
                        else "Process state unknown" + if (error.isNotBlank()) " · " + error else ""
                    }
                } catch (_: Exception) {
                    "Monitoring unavailable · process check failed"
                }
                handler.post {
                    checkInProgress = false
                    updateNotification(state)
                    handler.postDelayed(this, 15000)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_START) {
            stopSelf()
            return START_NOT_STICKY
        }
        targetPackage = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        targetLabel = intent.getStringExtra(EXTRA_LABEL) ?: targetPackage
        val keepAwake = intent.getBooleanExtra(EXTRA_KEEP_AWAKE, false)
        if (keepAwake) {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FreeformLauncher:BackgroundGuard").apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        } else {
            releaseWakeLock()
        }
        startForeground(NOTIFICATION_ID, buildNotification(if (keepAwake) "Guard active · CPU lock ON" else "Guard active · CPU lock OFF"))
        handler.removeCallbacks(checker)
        handler.post(checker)
        return START_NOT_STICKY
    }

    private fun updateNotification(message: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(message))
    }

    private fun buildNotification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Background Guard · " + targetLabel)
            .setContentText(message)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Background Guard", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun releaseWakeLock() {
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (_: Exception) {}
        wakeLock = null
    }

    override fun onDestroy() {
        handler.removeCallbacks(checker)
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
