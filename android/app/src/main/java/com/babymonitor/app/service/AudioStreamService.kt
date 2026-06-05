package com.babymonitor.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.babymonitor.app.R
import kotlinx.coroutines.*
import okhttp3.*
import okio.ByteString
import okio.ByteString.Companion.toByteString

/**
 * Servicio en primer plano que gestiona la captura/reproducción de audio
 * y la transmisión WebSocket.
 *
 * Modos:
 *  - EMITTER: graba con AudioRecord y envía bytes al servidor.
 *  - RECEIVER: recibe bytes del servidor y los reproduce con AudioTrack.
 */
class AudioStreamService : Service() {

    companion object {
        private const val CHANNEL_ID = "baby_monitor_channel"
        private const val SAMPLE_RATE = 16000       // 16 kHz, suficiente para voz
        private const val CHANNEL_CONFIG_IN = AudioFormat.CHANNEL_IN_MONO
        private const val CHANNEL_CONFIG_OUT = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var webSocket: WebSocket? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var mode: String = "EMITTER"

    // -------------------------------------------------------------------------
    // Ciclo de vida del servicio
    // -------------------------------------------------------------------------

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        mode = intent?.getStringExtra("MODE") ?: "EMITTER"
        val serverUrl = intent?.getStringExtra("SERVER_URL") ?: return START_NOT_STICKY

        startForeground(1, buildNotification(mode))
        connectWebSocket(serverUrl, mode)

        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        webSocket?.close(1000, "Service stopped")
        audioRecord?.stop()
        audioRecord?.release()
        audioTrack?.stop()
        audioTrack?.release()
        super.onDestroy()
    }

    // -------------------------------------------------------------------------
    // WebSocket
    // -------------------------------------------------------------------------

    private fun connectWebSocket(serverUrl: String, mode: String) {
        val endpoint = if (mode == "EMITTER") "/ws/emitter" else "/ws/receiver"
        // Convertir http:// a ws:// si es necesario
        val wsUrl = serverUrl
            .replace("https://", "wss://")
            .replace("http://", "ws://")
            .trimEnd('/') + endpoint

        val client = OkHttpClient()
        val request = Request.Builder().url(wsUrl).build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                this@AudioStreamService.webSocket = webSocket
                if (mode == "EMITTER") {
                    scope.launch { startEmitting() }
                } else {
                    scope.launch { prepareReceiver() }
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                if (mode == "RECEIVER") {
                    audioTrack?.write(bytes.toByteArray(), 0, bytes.size)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                stopSelf()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                stopSelf()
            }
        }

        client.newWebSocket(request, listener)
    }

    // -------------------------------------------------------------------------
    // Modo Emisor: captura de micrófono
    // -------------------------------------------------------------------------

    private fun startEmitting() {
        val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG_IN, AUDIO_FORMAT)
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG_IN,
            AUDIO_FORMAT,
            bufferSize
        )
        audioRecord?.startRecording()

        val buffer = ByteArray(bufferSize)
        while (scope.isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            val read = audioRecord?.read(buffer, 0, bufferSize) ?: break
            if (read > 0) {
                webSocket?.send(buffer.copyOf(read).toByteString())
            }
        }
    }

    // -------------------------------------------------------------------------
    // Modo Receptor: reproducción de audio
    // -------------------------------------------------------------------------

    private fun prepareReceiver() {
        val bufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG_OUT, AUDIO_FORMAT)
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AUDIO_FORMAT)
                    .setChannelMask(CHANNEL_CONFIG_OUT)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack?.play()
    }

    // -------------------------------------------------------------------------
    // Notificación de primer plano (requerida por Android 8+)
    // -------------------------------------------------------------------------

    private fun buildNotification(mode: String): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Baby Monitor",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val modeText = if (mode == "EMITTER") "Transmitiendo audio 🔴" else "Escuchando audio 🔊"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Baby Monitor activo")
            .setContentText(modeText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }
}
