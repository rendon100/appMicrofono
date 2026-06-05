package com.babymonitor.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.babymonitor.app.R
import com.babymonitor.app.service.AudioStreamService

/**
 * Pantalla Emisor: captura audio del micrófono y lo transmite al servidor.
 * Muestra indicador visual claro de que el micrófono está activo.
 */
class EmitterActivity : AppCompatActivity() {

    private val PERMISSION_REQUEST_CODE = 100
    private var serverUrl: String = ""
    private var isStreaming = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emitter)

        serverUrl = intent.getStringExtra("SERVER_URL") ?: ""

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val btnToggle = findViewById<Button>(R.id.btnToggle)

        btnToggle.setOnClickListener {
            if (isStreaming) {
                stopStreaming()
                btnToggle.text = "Iniciar transmisión"
                tvStatus.text = "⚪ Micrófono inactivo"
            } else {
                requestMicPermissionAndStart()
            }
        }
    }

    private fun requestMicPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startStreaming()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun startStreaming() {
        isStreaming = true
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val btnToggle = findViewById<Button>(R.id.btnToggle)

        tvStatus.text = "🔴 TRANSMITIENDO - Micrófono activo"
        btnToggle.text = "Detener transmisión"

        val intent = Intent(this, AudioStreamService::class.java).apply {
            putExtra("SERVER_URL", serverUrl)
            putExtra("MODE", "EMITTER")
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopStreaming() {
        isStreaming = false
        stopService(Intent(this, AudioStreamService::class.java))
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startStreaming()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isStreaming) stopStreaming()
    }
}
