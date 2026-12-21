package app.quickocr

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val tv = TextView(this).apply {
            text = "OCR"
            textSize = 14f
            setTextColor(0xffffffff.toInt())
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xff6750a4.toInt())
                setStroke(2, 0xffffffff.toInt())
            }
            elevation = 12f
        }
        val p = WindowManager.LayoutParams(58, 58,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20; y = 240
        }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; true }
                MotionEvent.ACTION_MOVE -> { p.x=(ox + sx-e.rawX).toInt(); p.y=(oy + e.rawY-sy).toInt(); wm.updateViewLayout(tv,p); true }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(e.ratX-sx)<12 && kotlin.math.abs(e.rawY-sy)<12) {
                        sendBroadcast(Intent(CaptureService.ACTION_SELECT).setPackage(packageName))
                    }
                    true
                }
                else -> true
            }
        }
        wm.addView(tv,p); bubble=tv
    }
    override fun onDestroy() { bubble?.let { wm.removeView(it) }; bubble=null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
