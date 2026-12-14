package com.example.jblcharge4eq

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class SoundBoostService : Service() {

    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initAudioEffects()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                releaseAudioEffects()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE, null -> {
                startForeground(NOTIFICATION_ID, buildNotification())
                val bass = intent?.getIntExtra(EXTRA_BASS, 650) ?: 650
                val lowMillibels = intent?.getIntExtra(EXTRA_LOW, 400) ?: 400
                val highMillibels = intent?.getIntExtra(EXTRA_HIGH, 300) ?: 300
                applyEffects(bass, lowMillibels, highMillibels)
            }
        }
        return START_STICKY
    }

    private fun initAudioEffects() {
        try {
            bassBoost = BassBoost(0, 0).apply {
                enabled = true
            }
        } catch (_: Exception) {
            bassBoost = null
        }

        try {
            equalizer = Equalizer(0, 0).apply {
                enabled = true
            }
        } catch (_: Exception) {
            equalizer = null
        }
    }

    private fun applyEffects(bassStrength: Int, lowMillibels: Int, highMillibels: Int) {
        bassBoost?.let { bb ->
            try {
                bb.enabled = true
                val clamped = bassStrength.coerceIn(0, 1000).toShort()
                bb.setStrength(clamped)
            } catch (_: Exception) {
            }
        }

        equalizer?.let { eq ->
            try {
                eq.enabled = true
                val bands = eq.numberOfBands
                if (bands > 0) {
                    val minLevel = eq.bandLevelRange[0].toInt()
                    val maxLevel = eq.bandLevelRange[1].toInt()
                    val lowTarget = lowMillibels.coerceIn(minLevel, maxLevel).toShort()
                    val highTarget = highMillibels.coerceIn(minLevel, maxLevel).toShort()

                    eq.setBandLevel(0.toShort(), lowTarget)
                    if (bands > 1) {
                        eq.setBandLevel((bands - 1).toShort(), highTarget)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun releaseAudioEffects() {
        try {
            bassBoost?.enabled = false
            bassBoost?.release()
        } catch (_: Exception) {
        }
        bassBoost = null

        try {
            equalizer?.enabled = false
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JBL Charge 4 EQ",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("JBL Charge 4 EQ")
            .setContentText("Аудиоэффекты активны в фоне")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        releaseAudioEffects()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "jbl_eq_channel"
        const val NOTIFICATION_ID = 101

        const val ACTION_START = "com.example.jblcharge4eq.action.START"
        const val ACTION_UPDATE = "com.example.jblcharge4eq.action.UPDATE"
        const val ACTION_STOP = "com.example.jblcharge4eq.action.STOP"

        const val EXTRA_BASS = "extra_bass"
        const val EXTRA_LOW = "extra_low"
        const val EXTRA_HIGH = "extra_high"
    }
}
