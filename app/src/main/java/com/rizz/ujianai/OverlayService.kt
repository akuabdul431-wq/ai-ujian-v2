package com.rizz.ujianai

import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import kotlinx.coroutines.*

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1, buildNotification())
        addBubble()
    }

    private fun addBubble() {
        val tv = TextView(this).apply {
            text = "🤖"
            textSize = 22f
            gravity = Gravity.CENTER
            setBackgroundColor(0xCC00C853.toInt())
        }
        val size = (56 * resources.displayMetrics.density).toInt()
        val lp = WindowManager.LayoutParams(
            size, size,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20; y = 300
        }
        tv.setOnTouchListener(object : View.OnTouchListener {
            var ix = 0; var iy = 0; var tx = 0f; var ty = 0f; var moved = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { ix = lp.x; iy = lp.y; tx = e.rawX; ty = e.rawY; moved = false }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                        if (dx * dx + dy * dy > 100) moved = true
                        lp.x = ix + dx; lp.y = iy + dy
                        wm.updateViewLayout(v, lp)
                    }
                    MotionEvent.ACTION_UP -> if (!moved) togglePanel()
                }
                return true
            }
        })
        bubble = tv
        wm.addView(tv, lp)
    }

    private fun togglePanel() {
        if (panel != null) { wm.removeView(panel); panel = null; return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xF0101014.toInt())
            setPadding(24, 24, 24, 24)
        }
        val result = TextView(this).apply {
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            text = "Tap tombol di bawah buat baca soal di layar."
        }
        val btnRead = Button(this).apply {
            text = "BACA SOAL & JAWAB"
            setOnClickListener {
                val text = AiAccessibilityService.instance?.dumpScreenText() ?: ""
                if (text.isBlank()) {
                    result.text = "Tidak bisa baca layar. Pastikan Layanan Aksesibilitas aktif."
                    return@setOnClickListener
                }
                result.text = "Soal terbaca:\n${text.take(200)}...\n\nMemproses..."
                scope.launch(Dispatchers.IO) {
                    val answer = LlmClient.ask(text.take(2000))
                    withContext(Dispatchers.Main) {
                        result.text = "📖 SOAL:\n${text.take(400)}\n\n✅ JAWABAN:\n$answer"
                    }
                }
            }
        }
        val close = Button(this).apply {
            text = "X"
            setOnClickListener { togglePanel() }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(TextView(this@OverlayService).apply {
                text = "AI Ujian Overlay"
                setTextColor(0xFFFFFFFF.toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(close)
        }

        root.addView(header)
        root.addView(result)
        root.addView(btnRead)

        val w = (resources.displayMetrics.widthPixels * 0.92).toInt()
        val h = (resources.displayMetrics.heightPixels * 0.55).toInt()
        val lp = WindowManager.LayoutParams(
            w, h,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }

        panel = root
        wm.addView(root, lp)
    }

    private fun buildNotification(): Notification {
        val ch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val c = NotificationChannel("fai", "AI Ujian Overlay", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(c)
            "fai"
        } else "fai"
        return Notification.Builder(this, ch)
            .setContentTitle("AI Ujian Overlay aktif")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        bubble?.let { wm.removeView(it) }
        panel?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
