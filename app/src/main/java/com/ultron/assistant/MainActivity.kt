package com.ultron.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Allow Ultron Live screen to appear even when phone screen is locked/off
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.tvStatus)

        val btnStart = findViewById<Button>(R.id.btnStartUltron)
        val btnStop = findViewById<Button>(R.id.btnStopUltron)

        btnStart.setOnClickListener {
            requestPermissionsAndStart()
        }

        btnStop.setOnClickListener {
            stopService(Intent(this, UltronService::class.java))
            statusText.text = "Ultron Standby Stopped."
        }

        intent.getStringExtra("ultron_reply")?.let { reply ->
            statusText.text = "ULTRON: $reply"
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra("ultron_reply")?.let { reply ->
            statusText.text = "ULTRON: $reply"
        }
    }

    private fun requestPermissionsAndStart() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        } else {
            startUltronService()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            startUltronService()
        } else {
            statusText.text = "Microphone permission is required for Ultron."
        }
    }

    private fun startUltronService() {
        val serviceIntent = Intent(this, UltronService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        statusText.text = "Ultron Active in Background! Say 'Ultron' or 'Raj' anytime."
    }
}
