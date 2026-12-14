package com.example.jblcharge4eq

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var bassLabel: TextView
    private lateinit var lowLabel: TextView
    private lateinit var highLabel: TextView
    private lateinit var bassSeekBar: SeekBar
    private lateinit var lowSeekBar: SeekBar
    private lateinit var highSeekBar: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        bassLabel = findViewById(R.id.bassLabel)
        lowLabel = findViewById(R.id.lowLabel)
        highLabel = findViewById(R.id.highLabel)
        bassSeekBar = findViewById(R.id.bassSeekBar)
        lowSeekBar = findViewById(R.id.lowSeekBar)
        highSeekBar = findViewById(R.id.highSeekBar)

        val applyButton: Button = findViewById(R.id.applyButton)
        val stopButton: Button = findViewById(R.id.stopButton)

        requestNotificationPermissionIfNeeded()
        updateLabels()

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateLabels()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }

        bassSeekBar.setOnSeekBarChangeListener(listener)
        lowSeekBar.setOnSeekBarChangeListener(listener)
        highSeekBar.setOnSeekBarChangeListener(listener)

        applyButton.setOnClickListener {
            sendServiceCommand(SoundBoostService.ACTION_START)
            statusText.text = "Статус: эффекты запущены"
        }

        stopButton.setOnClickListener {
            sendServiceCommand(SoundBoostService.ACTION_STOP)
            statusText.text = "Статус: остановлено"
        }
    }

    private fun updateLabels() {
        val bass = bassSeekBar.progress
        val low = lowSeekBar.progress - 1000
        val high = highSeekBar.progress - 1000

        bassLabel.text = "Bass Boost: $bass"
        lowLabel.text = "Низкие частоты: ${formatMillibels(low)}"
        highLabel.text = "Высокие частоты: ${formatMillibels(high)}"
    }

    private fun formatMillibels(value: Int): String {
        return if (value >= 0) "+$value mB" else "$value mB"
    }

    private fun sendServiceCommand(action: String) {
        try {
            val intent = Intent(this, SoundBoostService::class.java).apply {
                this.action = action
                putExtra(SoundBoostService.EXTRA_BASS, bassSeekBar.progress)
                putExtra(SoundBoostService.EXTRA_LOW, lowSeekBar.progress - 1000)
                putExtra(SoundBoostService.EXTRA_HIGH, highSeekBar.progress - 1000)
            }
            if (action == SoundBoostService.ACTION_STOP) {
                startService(intent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(this, intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            statusText.text = "Ошибка запуска: ${e.message ?: "неизвестно"}"
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
}
