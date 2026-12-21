package app.quickocr

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class SelectionView(context: Context, private val screen: Bitmap, private val onDone: (Bitmap) -> Unit) : View(context) {
    private val shade = Paint().apply { color = 0x88000000.toInt() }
    private val border = Paint().apply { color = 0xffb69cff.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f }
    private val fill = Paint().apply { color = 0x226750a4 }
    private var sx = 0f; private var sy = 0f; private var ex = 0f; private var ey = 0f
    private var active = false
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0x88000000.toInt())
        if (active) {
            val r = rect()
            canvas.drawBitmap(screen, null, Rect(0,0,width,height), Paint())
            canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),shade)
            canvas.drawBitmap(screen, Rect(r.left.toInt().coerceAtLeast(0), r.top.toInt().coerceAtLeast(0),
                r.right.toInt().coerceAtMost(width), r.bottom.toInt().coerceAtMost(height)),
                Rect(r.left.toInt(),r.top.toInt(),r.right.toInt(),r.bottom.toInt()), Paint())
            canvas.drawRect(r, fill); canvas.drawRect(r, border)
        }
    }
    private fun rect() = RectF(minOf(sx,ex), minOf(sy,ey), maxOf(sx,ex), maxOf(sy,ey))
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { sx=event.x; sy=event.y; ex=sx; ey=sy; active=true; invalidate(); return true }
            MotionEvent.ACTION_MOVE -> { ex=event.x; ey=event.y; invalidate(); return true }
            MotionEvent.ACTION_UP -> {
                ex=event.x; ey=event.y
                val r=rect()
                if (r.width()>12 && r.height()>12) {
                    val sxScale=screen.width.toFloat()/width
                    val syScale=screen.height.toFloat()/height
                    val crop=Bitmap.createBitmap(screen,
                        (r.left*sxScale).toInt().coerceIn(0,screen.width-1),
                        (r.top*syScale).toInt().coerceIn(0,screen.height-1),
                        (r.width()*sxScale).toInt().coerceAtLeast(1).coerceAtMost(screen.width-(r.left*sxScale).toInt().coerceIn(0,screen.width-1)),
                        (r.height()*syScale).toInt().coerceAtLeast(1).coerceAtMost(screen.height-(r.top*syScale).toInt().coerceIn(0,screen.height-1)))
                    onDone(crop)
                }
                return true
            }
        }
        return true
    }
}
