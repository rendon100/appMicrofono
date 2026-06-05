package com.babymonitor.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.babymonitor.app.R
import com.babymonitor.app.service.AudioStreamService

/**
 * Pantalla Receptor: recibe audio del servidor y lo reproduce.
 */
class ReceiverActivity : AppCompatActivity() {

    private var serverUrl: String = ""
    private var isListening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_receiver)

        serverUrl = intent.getStringExtra("SERVER_URL") ?: ""

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val btnToggle = findViewById<Button>(R.id.btnToggle)

        btnToggle.setOnClickListener {
            if (isListening) {
                stopListening()
                btnToggle.text = "Iniciar escucha"
                tvStatus.text = "⚪ Desconectado"
            } else {
                startListening()
                btnToggle.text = "Detener escucha"
                tvStatus.text = "🔊 Escuchando en tiempo real..."
            }
        }
    }

    private fun startListening() {
        isListening = true
        val intent = Intent(this, AudioStreamService::class.java).apply {
            putExtra("SERVER_URL", serverUrl)
            putExtra("MODE", "RECEIVER")
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopListening() {
        isListening = false
        stopService(Intent(this, AudioStreamService::class.java))
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isListening) stopListening()
    }
}
