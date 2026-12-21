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
import kotlin.math.abs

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

        val params = WindowManager.LayoutParams(
            58,
            58,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 240
        }

        var startX = 0f
        var startY = 0f
        var originalX = 0
        var originalY = 0

        tv.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    originalX = params.x
                    originalY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (originalX + startX - event.rawX).toInt()
                    params.y = (originalY + event.rawY - startY).toInt()
                    wm.updateViewLayout(tv, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - startX) < 12 && abs(event.rawY - startY) < 12) {
                        sendBroadcast(Intent(CaptureService.ACTION_SELECT).setPackage(packageName))
                    }
                    true
                }
                else -> true
            }
        }

        wm.addView(tv, params)
        bubble = tv
    }

    override fun onDestroy() {
        bubble?.let { wm.removeView(it) }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
