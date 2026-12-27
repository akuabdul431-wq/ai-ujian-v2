package com.rizz.ujianai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val btnOverlayPerm = Button(this).apply {
            text = "1. Izinkan Tampil di Atas Aplikasi"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }

        val btnAccess = Button(this).apply {
            text = "2. Aktifkan Layanan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. NYALAKAN FLOATING AI"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Izinkan overlay dulu", Toast.LENGTH_SHORT).show()
                } else {
                    ContextCompat.startForegroundService(this@MainActivity,
                        Intent(this@MainActivity, OverlayService::class.java))
                }
            }
        }

        val btnStop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        root.addView(btnOverlayPerm)
        root.addView(btnAccess)
        root.addView(btnStart)
        root.addView(btnStop)
        setContentView(root)
    }
}
