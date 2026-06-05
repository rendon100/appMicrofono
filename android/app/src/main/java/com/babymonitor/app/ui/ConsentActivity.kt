package com.babymonitor.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.babymonitor.app.R

/**
 * Pantalla de consentimiento obligatoria.
 * El usuario debe aceptar explícitamente antes de continuar.
 * Informa claramente que el micrófono será usado y el audio transmitido.
 */
class ConsentActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_consent)

        val checkConsent = findViewById<CheckBox>(R.id.checkConsent)
        val btnAccept = findViewById<Button>(R.id.btnAccept)

        btnAccept.setOnClickListener {
            if (checkConsent.isChecked) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(
                    this,
                    "Debes aceptar los términos para continuar",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
