package app.quickocr

import android.app.*
import android.content.*
import android.graphics.*
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.*
import android.widget.Toast
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.concurrent.Executors

class CaptureService : Service() {
    companion object {
        const val ACTION_START = "app.quickocr.START"
        const val ACTION_SELECT = "app.quickocr.SELECT"
        const val EXTRA_RESULT = "resultCode"
        const val EXTRA_DATA = "resultData"
        private const val CHANNEL = "quickocr_capture"
    }
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var selection: SelectionView? = null
    private val worker = Executors.newSingleThreadExecutor()
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_SELECT) captureFrame()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Quick OCR capture", NotificationManager.IMPORTANCE_LOW))
        registerReceiver(receiver, IntentFilter(ACTION_SELECT), RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START) {
            startForeground(9, Notification.Builder(this, CHANNEL)
                .setContentTitle("Quick OCR активен")
                .setContentText("Нажми плавающую кнопку, чтобы выделить текст")
                .setSmallIcon(android.R.drawable.ic_menu_search).build())
            val code = intent.getIntExtra(EXTRA_RESULT, Activity.RESULT_CANCELED)
            val data = intent.getParcelableExtra<Intent>(EXTRA_DATA)
            if (data != null) {
                val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                projection = mgr.getMediaProjection(code, data)
                val dm = resources.displayMetrics
                reader = ImageReader.newInstance(dm.widthPixels, dm.heightPixels, PixelFormat.RGBA_8888, 3)
                display = projection?.createVirtualDisplay("QuickOCR", dm.widthPixels, dm.heightPixels,
                    dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, null)
            }
        }
        return START_STICKY
    }

    private fun captureFrame() {
        val image = reader?.acquireLatestImage()
        if (image == null) {
            Toast.makeText(this, "Не удалось получить экран. Попробуй ещё раз.", Toast.LENGTH_SHORT).show()
            return
        }
        val bitmap = imageToBitmap(image)
        image.close()
        showSelector(bitmap)
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowPadding = plane.rowStride - pixelStride * image.width
        val padded = Bitmap.createBitmap(image.width + rowPadding / pixelStride, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        return Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
    }

    private fun showSelector(bitmap: Bitmap) {
        selection?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        val view = SelectionView(this, bitmap) { crop ->
            selection?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
            selection = null
            worker.execute { recognizeAndCopy(crop) }
        }
        selection = view
        val params = WindowManager.LayoutParams(-1, -1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        (getSystemService(WINDOW_SERVICE) as WindowManager).addView(view, params)
    }

    private fun recognizeAndCopy(bitmap: Bitmap) {
        try {
            val dir = File(filesDir, "tessdata")
            if (!dir.exists()) dir.mkdirs()
            val eng = File(dir, "eng.traineddata")
            val rus = File(dir, "rus.traineddata")
            if (!eng.exists()) URL("https://github.com/tesseract-ocr/tessdata_fast/raw/main/eng.traineddata").openStream().use { input -> FileOutputStream(eng).use { input.copyTo(it) } }
            if (!rus.exists()) URL("https://github.com/tesseract-ocr/tessdata_fast/raw/main/rus.traineddata").openStream().use { input -> FileOutputStream(rus).use { input.copyTo(it) } }
            val api = TessBaseAPI()
            if (!api.init(filesDir.absolutePath, "eng+rus")) error("OCR init failed")
            api.setImage(bitmap)
            val text = api.utF8Text.orEmpty().trim()
            // This Tesseract4Android API version does not expose TessBaseAPI.end().
            Handler(Looper.getMainLooper()).post {
                if (text.isNotBlank()) {
                    val clip = ClipData.newPlainText("Recognized text", text)
                    (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
                    Toast.makeText(this, "Copied!", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(this, "Текст не найден", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(this, "OCR error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        display?.release()
        reader?.close()
        projection?.stop()
        worker.shutdownNow()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}