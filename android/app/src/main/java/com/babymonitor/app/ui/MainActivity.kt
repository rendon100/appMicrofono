package com.babymonitor.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import com.babymonitor.app.BuildConfig
import com.babymonitor.app.R

/**
 * Pantalla principal: elige modo Emisor o Receptor e ingresa la IP del servidor.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        val etServerUrl = findViewById<EditText>(R.id.etServerUrl)
        val btnStart = findViewById<Button>(R.id.btnStart)

        etServerUrl.setText(BuildConfig.DEFAULT_SERVER_URL)

        btnStart.setOnClickListener {
            val typedUrl = etServerUrl.text.toString().trim()
            val serverUrl = if (typedUrl.isNotEmpty()) typedUrl else BuildConfig.DEFAULT_SERVER_URL

            if (serverUrl.contains("tu-servidor-publico.com", ignoreCase = true)) {
                etServerUrl.error = "Configura una URL pública real en BuildConfig.DEFAULT_SERVER_URL"
                return@setOnClickListener
            }

            val isEmitter = radioGroup.checkedRadioButtonId == R.id.radioEmitter
            val intent = if (isEmitter) {
                Intent(this, EmitterActivity::class.java)
            } else {
                Intent(this, ReceiverActivity::class.java)
            }
            intent.putExtra("SERVER_URL", serverUrl)
            startActivity(intent)
        }
    }
}
