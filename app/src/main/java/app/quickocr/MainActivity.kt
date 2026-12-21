package app.quickocr

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val requestCapture = 401
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }
        layout.addView(TextView(this).apply {
            text = "QuickOCR\n\n1. Ð¢Ð°Ð·ÑÐµÑÐ¸ÑÑ Ð¾ÑÐ¾Ð±ÑÐ°Ð¶ÐµÐ½Ð¸Ðµ Ð¿Ð¾Ð²ÐµÑÑ Ð´ÑÑÐ³Ð¸Ñ Ð¿ÑÐ¸Ð»Ð¾Ð¶ÐµÐ½Ð¸Ð¹.\n2. ÐÐ°Ð¶Ð¼Ð¸ Â«ÐÐ°Ð¿ÑÑÑÐ¸ÑÑ Ð¿ÑÐ·ÑÑÑÐºÂ».\n3. ÐÐ»Ñ Ð¿ÐµÑÐ²Ð¾Ð³Ð¾ Ð·Ð°ÑÐ²Ð°ÑÐ° Android Ð¿Ð¾Ð¿ÑÐ¾ÑÐ¸Ñ ÑÐ°Ð·ÑÐµÑÐµÐ½Ð¸Ðµ Ð½Ð° Ð·Ð°Ð¿Ð¸ÑÑ ÑÐºÑÐ°Ð½Ð°.\n\nÐ Ð°ÑÐ¿Ð¾Ð·Ð½Ð°Ð²Ð°Ð½Ð¸Ðµ Ð²ÑÐ¿Ð¾Ð»Ð½ÑÐµÑÑÑ Ð½Ð° ÑÑÑÑÐ¾Ð¹ÑÑÐ²Ðµ."
            textSize = 17f
        })
        layout.addView(Button(this).apply {
            text = "Ð Ð°Ð·ÑÐµÑÐ¸ÑÑ Ð¾ÑÐ¾Ð±ÑÐ°Ð¶ÐµÐ½Ð¸Ðµ Ð¿Ð¾Ð²ÐµÑÑ Ð¿ÑÐ¸Ð»Ð¾Ð¶ÐµÐ½Ð¸Ð¹"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })
        layout.addView(Button(this).apply {
            text = "ÐÐ°Ð¿ÑÑÑÐ¸ÑÑ Ð¿ÑÐ·ÑÑÑÐº"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, OverlayService::class.java))
                    beginCapturePermission()
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            }
        })
        setContentView(ÿ±å½ÕÐ¤(ô((ÁÉ¥ÙÑÕ¸¥¹ÁÑÕÉAÉµ¥ÍÍ¥½¸ ¤ì(Ù°µÈôÑMåÍÑµMÉÙ¥¡½¹ÑáÐ¹5%}AI=)Q%=9}MIY%¤Ì5¥AÉ½©Ñ¥½¹5¹È(ÍÑÉÑÑ¥Ù¥Ñå½ÉIÍÕ±Ð¡µÈ¹ÉÑMÉ¹ÁÑÕÉ%¹Ñ¹Ð ¤°ÉÅÕÍÑÁÑÕÉ¤(ô((ÁÉÑ ÁÉÑäÁ±Ñ½É´A$ì­ÁÐ½ÈÉ½Ù¥½µÁÑ¥¥±¥Ñä¤(½ÙÉÉ¥Õ¸½¹Ñ¥Ù¥ÑåIÍÕ±Ð¡ÉÅÕÍÑ½è%¹Ð°ÉÍÕ±Ñ½è%¹Ð°Ñè%¹Ñ¹Ðü¤ì(ÍÕÁÈ¹½¹Ñ¥Ù¥ÑåIÍÕ±Ð¡ÉÅÕÍÑ½°ÉÍÕ±Ñ½°Ñ¤(¥¡ÉÅÕÍÑ½ôôÉÅÕÍÑÁÑÕÉÉÍÕ±Ñ½ôôIMU1Q}=,Ñô¹Õ±°¤ì(Ù°ÍÙô%¹Ñ¹Ð¡Ñ¡¥Ì°ÁÑÕÉMÉÙ¥èé±ÍÌ¹©Ù¤¹ÁÁ±äì(Ñ¥½¸ôÁÑÕÉMÉÙ¥¹Q%=9}MQIP(ÁÕÑáÑÉ¡ÁÑÕÉMÉÙ¥¹aQI}IMU1P°ÉÍÕ±Ñ½¤(ÁÕÑáÑÉ¡ÁÑÕÉMÉÙ¥¹aQI}Q°Ñ¤(ô(ÍÑÉÑ½ÉÉ½Õ¹MÉÙ¥¡ÍÙ¤(¥¹¥Í  ¤(ô(ô)ô(