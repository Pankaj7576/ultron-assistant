package com.ultron.assistant

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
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
    private lateinit var transcriptText: TextView
    private lateinit var hudTitle: TextView
    private lateinit var btnPersona: Button
    private lateinit var orbView: UltronOrbView
    private var isJarvis = false

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val speaking = intent?.getBooleanExtra("speaking", false) ?: false
            val listening = intent?.getBooleanExtra("listening", false) ?: false
            val message = intent?.getStringExtra("message")
            val transcript = intent?.getStringExtra("transcript")
            orbView.setState(speaking, listening, isJarvis)
            if (!transcript.isNullOrBlank()) transcriptText.text = transcript
            if (!message.isNullOrBlank()) statusText.text = message
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.tvStatus)
        transcriptText = findViewById(R.id.tvTranscript)
        hudTitle = findViewById(R.id.tvHudTitle)
        btnPersona = findViewById(R.id.btnVoicePersona)
        orbView = findViewById(R.id.ultronOrb)
        val btnStart = findViewById<Button>(R.id.btnStartUltron)
        val btnStop = findViewById<Button>(R.id.btnStopUltron)

        btnPersona.setOnClickListener {
            isJarvis = !isJarvis
            btnPersona.text = if (isJarvis) "Voice: JARVIS" else "Voice: ULTRON"
            hudTitle.text = if (isJarvis) "JARVIS // NEURAL CORE" else "ULTRON // NEURAL CORE"
            hudTitle.setTextColor(Color.parseColor(if (isJarvis) "#38BDF8" else "#EF4444"))
            orbView.setState(false, true, isJarvis)
            val voiceIntent = Intent("com.ultron.assistant.VOICE_MODE").apply {
                setPackage(packageName)
                putExtra("jarvis", isJarvis)
            }
            sendBroadcast(voiceIntent)
        }
        btnStart.setOnClickListener { requestPermissionsAndStart() }
        btnStop.setOnClickListener {
            stopService(Intent(this, UltronService::class.java))
            orbView.setState(false, false, isJarvis)
            statusText.text = "Ultron Standby Stopped."
        }
        intent.getStringExtra("ultron_reply")?.let { statusText.text = it }
        intent.getStringExtra("user_transcript")?.let { transcriptText.text = it }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter("com.ultron.assistant.STATE")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) registerReceiver(stateReceiver, filter, RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(stateReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        try { unregisterReceiver(stateReceiver) } catch (_: Exception) {}
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra("ultron_reply")?.let { statusText.text = it }
        intent?.getStringExtra("user_transcript")?.let { transcriptText.text = it }
    }

    private fun requestPermissionsAndStart() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) needed.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = needed.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        else startUltronService()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startUltronService()
        else statusText.text = "Microphone permission is required for Ultron."
    }

    private fun startUltronService() {
        ContextCompat.startForegroundService(this, Intent(this, UltronService::class.java))
        orbView.setState(false, true, isJarvis)
        statusText.text = "Online! बोलें 'अल्ट्रॉन' + कोई भी काम।"
    }
}