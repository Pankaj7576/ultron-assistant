package com.ultron.assistant

import android.app.*
import android.content.Intent
import android.os.*
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.*

class UltronService : Service(), TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isDestroyed = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        // Keep CPU awake so Ultron can listen even when the screen turns off
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Ultron::VoiceWakeLock")
        wakeLock?.acquire(60 * 60 * 1000L) // 1 hour renewable

        tts = TextToSpeech(this, this)
        startForeground(1, buildNotification("Ultron is listening in background..."))
        handler.post { startListening() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            // Deep Ultron-like pitch and measured cadence
            tts?.setPitch(0.45f)
            tts?.setSpeechRate(0.88f)
        }
    }

    private fun startListening() {
        if (isDestroyed) return
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                // Restart listening automatically after short delay
                handler.postDelayed({ startListening() }, 700)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()?.lowercase(Locale.getDefault()) ?: ""
                handleSpokenText(spoken)
                handler.postDelayed({ startListening() }, 500)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    private fun handleSpokenText(spoken: String) {
        val wakeWords = listOf("अल्ट्रॉन", "अल्ट्रोन", "ultron", "राज", "raj")
        val matchedWake = wakeWords.firstOrNull { spoken.contains(it) } ?: return

        val command = spoken.substringAfter(matchedWake).trim()
        val reply = when {
            command.isEmpty() -> "मैं अल्ट्रॉन हूँ। बोलिए, क्या आदेश है?"
            command.contains("समय") || command.contains("time") -> {
                val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                "अभी समय $now हो रहा है।"
            }
            command.contains("तारीख") || command.contains("date") -> {
                val today = SimpleDateFormat("dd MMMM yyyy", Locale("hi", "IN")).format(Date())
                "आज की तारीख $today है।"
            }
            else -> "मैंने सुना: $command। मैं आपकी सहायता के लिए तैयार हूँ।"
        }

        // Speak in deep Ultron voice
        tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "ULTRON_UTTERANCE")

        // Wake up Ultron Live screen even if screen was off
        val uiIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("ultron_reply", reply)
        }
        startActivity(uiIntent)
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, "ultron_channel")
            .setContentTitle("Ultron Voice Assistant")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan = NotificationChannel("ultron_channel", "Ultron Background", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(chan)
        }
    }

    override fun onDestroy() {
        isDestroyed = true
        speechRecognizer?.destroy()
        tts?.shutdown()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
